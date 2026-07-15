package kz.bay.parfume.service;

import kz.bay.parfume.dto.sale.SaleItemResponse;
import kz.bay.parfume.dto.sale.SaleRequest;
import kz.bay.parfume.dto.sale.SaleResponse;
import kz.bay.parfume.entity.bottle.Bottle;
import kz.bay.parfume.entity.cash.CashShift;
import kz.bay.parfume.entity.perfume.Perfume;
import kz.bay.parfume.entity.sale.Sale;
import kz.bay.parfume.entity.sale.SaleItem;
import kz.bay.parfume.enums.CashShiftStatus;
import kz.bay.parfume.enums.PerfumeStatus;
import kz.bay.parfume.enums.Role;
import kz.bay.parfume.enums.SaleItemType;
import kz.bay.parfume.exception.ApiException;
import kz.bay.parfume.repository.BottleRepository;
import kz.bay.parfume.repository.CashShiftRepository;
import kz.bay.parfume.repository.PerfumeRepository;
import kz.bay.parfume.repository.SaleItemRepository;
import kz.bay.parfume.repository.SaleRepository;
import kz.bay.parfume.repository.UserRepository;
import kz.bay.parfume.security.AuthenticatedUser;
import kz.bay.parfume.security.SecurityUtils;
import kz.bay.parfume.util.MoneyUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SaleService {

    private static final Pattern IDEMPOTENCY_KEY_PATTERN = Pattern.compile("^[A-Za-z0-9_-]{16,64}$");

    private final SaleRepository saleRepository;
    private final SaleItemRepository saleItemRepository;
    private final CashShiftRepository cashShiftRepository;
    private final PerfumeRepository perfumeRepository;
    private final BottleRepository bottleRepository;
    private final TelegramBotService telegramBotService;
    private final AuditLogService auditLogService;
    private final StockMovementService stockMovementService;
    private final UserRepository userRepository;
    private final SettingsService settingsService;

    @Transactional(readOnly = true)
    public List<SaleResponse> findAll() {
        AuthenticatedUser currentUser = SecurityUtils.requireCurrentUser();
        List<Sale> sales = currentUser.role() == Role.ADMIN
                ? saleRepository.findAllByOrderByCreatedAtDesc()
                : saleRepository.findAllByTraderIdOrderByCreatedAtDesc(currentUser.id());
        return sales.stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public SaleResponse findById(Long id) {
        AuthenticatedUser currentUser = SecurityUtils.requireCurrentUser();
        Sale sale = saleRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Продажа не найдена"));
        if (currentUser.role() != Role.ADMIN && !currentUser.id().equals(sale.getTraderId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "TRADER может видеть только свои продажи");
        }
        return toResponse(sale);
    }

    @Transactional
    public SaleResponse create(SaleRequest request) {
        return create(request, null);
    }

    @Transactional
    public SaleResponse create(SaleRequest request, String rawIdempotencyKey) {
        String idempotencyKey = normalizeIdempotencyKey(rawIdempotencyKey);
        AuthenticatedUser idempotencyUser = null;
        if (idempotencyKey != null) {
            idempotencyUser = SecurityUtils.requireCurrentUser();
            Sale existing = saleRepository.findByTraderIdAndIdempotencyKey(idempotencyUser.id(), idempotencyKey).orElse(null);
            if (existing != null) {
                return toResponse(existing);
            }
        }
        validateUniqueItems(request);
        // CashShiftService.close(...) acquires the same row lock. Locking the shift
        // before checking its status serializes sale creation with shift closing.
        CashShift shift = cashShiftRepository.findByIdForUpdate(request.shiftId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Кассовая смена не найдена"));
        if (idempotencyKey != null) {
            Sale existingAfterLock = saleRepository
                    .findByTraderIdAndIdempotencyKey(idempotencyUser.id(), idempotencyKey)
                    .orElse(null);
            if (existingAfterLock != null) {
                return toResponse(existingAfterLock);
            }
        }
        if (shift.getStatus() != CashShiftStatus.OPEN) {
            throw new ApiException(HttpStatus.CONFLICT, "Продажу можно провести только в открытой смене");
        }

        AuthenticatedUser currentUser = idempotencyUser == null ? SecurityUtils.requireCurrentUser() : idempotencyUser;
        if (currentUser.role() == Role.TRADER && !currentUser.id().equals(shift.getOpenedByUserId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "TRADER может проводить продажи только в своей кассовой смене");
        }

        Long traderId = currentUser.id();
        BigDecimal grossTotal = BigDecimal.ZERO;

        Sale sale = new Sale();
        sale.setShiftId(shift.getId());
        sale.setTraderId(traderId);
        sale.setIdempotencyKey(idempotencyKey);
        sale.setPaymentMethod(request.paymentMethod());
        sale.setGrossAmount(BigDecimal.ZERO);
        sale.setDiscountPercent(BigDecimal.ZERO);
        sale.setDiscountAmount(BigDecimal.ZERO);
        sale.setTotalAmount(BigDecimal.ZERO);
        sale.setCreatedAt(OffsetDateTime.now());
        Sale savedSale = saleRepository.save(sale);

        for (var itemRequest : request.items()) {
            SaleItemType itemType = resolveItemType(itemRequest.itemType(), itemRequest.perfumeId(), itemRequest.bottleId());
            if (itemType == SaleItemType.BOTTLE) {
                grossTotal = grossTotal.add(createBottleSaleItem(savedSale, itemRequest.bottleId(), itemRequest.quantity()));
            } else {
                grossTotal = grossTotal.add(createPerfumeSaleItem(savedSale, itemRequest.perfumeId(), itemRequest.quantity(), traderId));
            }
        }

        BigDecimal maxDiscountPercent = settingsService.getMaxSaleDiscountPercent();
        BigDecimal maxDiscountAmount = maxDiscountAmount(grossTotal, maxDiscountPercent);
        BigDecimal discountAmount = normalizeDiscountAmount(request, grossTotal);
        if (discountAmount.compareTo(maxDiscountAmount) > 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Максимальная скидка для этой продажи — " + MoneyUtils.tenge(maxDiscountAmount) + " ⃀ (" + maxDiscountPercent.stripTrailingZeros().toPlainString() + "%)");
        }
        if (discountAmount.compareTo(grossTotal) > 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Скидка не может быть больше суммы продажи");
        }
        BigDecimal discountPercent = discountPercent(grossTotal, discountAmount);
        BigDecimal finalTotal = grossTotal.subtract(discountAmount);

        savedSale.setGrossAmount(MoneyUtils.tenge(grossTotal));
        savedSale.setDiscountPercent(MoneyUtils.tenge(discountPercent));
        savedSale.setDiscountAmount(MoneyUtils.tenge(discountAmount));
        savedSale.setTotalAmount(MoneyUtils.tenge(finalTotal));
        Sale completedSale = saleRepository.save(savedSale);

        auditLogService.log(traderId, "SALE_CREATED", "SALE", completedSale.getId(), "shiftId=" + shift.getId() + "; gross=" + completedSale.getGrossAmount() + "; discount=" + completedSale.getDiscountAmount() + "; total=" + completedSale.getTotalAmount());
        telegramBotService.notifyAdmins("Проведена продажа. " + shiftLabel(shift)
                + ", продавец: " + authenticatedUserDisplayName(currentUser)
                + ", сумма: " + completedSale.getTotalAmount() + " ⃀");
        return toResponse(completedSale);
    }

    private String normalizeIdempotencyKey(String rawKey) {
        if (rawKey == null || rawKey.isBlank()) {
            return null;
        }
        String key = rawKey.trim();
        if (!IDEMPOTENCY_KEY_PATTERN.matcher(key).matches()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Idempotency-Key должен содержать 16–64 символа: буквы, цифры, '_' или '-'");
        }
        return key;
    }

    private BigDecimal createPerfumeSaleItem(Sale savedSale, Long perfumeId, Integer quantity, Long traderId) {
        if (perfumeId == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Выберите парфюм для продажи");
        }
        Perfume perfume = perfumeRepository.findByIdForUpdate(perfumeId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Парфюм не найден: " + perfumeId));
        if (perfume.getStatus() != PerfumeStatus.ACTIVE) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Парфюм архивирован: " + perfume.getSku());
        }
        int maxSaleVolumeMl = perfume.getMaxSaleVolumeMl() == null ? 5000 : perfume.getMaxSaleVolumeMl();
        if (quantity > maxSaleVolumeMl) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "За одну продажу можно списать максимум " + maxSaleVolumeMl + " мл по SKU " + perfume.getSku());
        }
        if (perfume.getStockQuantity() < quantity) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Недостаточно остатка в мл по SKU " + perfume.getSku());
        }

        BigDecimal unitPrice = MoneyUtils.tenge(perfume.getSalePrice());
        BigDecimal purchasePrice = MoneyUtils.tenge(perfume.getPurchasePrice());
        BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(quantity));

        SaleItem item = new SaleItem();
        item.setSaleId(savedSale.getId());
        item.setItemType(SaleItemType.PERFUME);
        item.setPerfumeId(perfume.getId());
        item.setBottleId(null);
        item.setQuantity(quantity);
        item.setUnitPrice(unitPrice);
        item.setPurchasePriceAtSale(purchasePrice);
        saleItemRepository.save(item);

        perfume.setStockQuantity(perfume.getStockQuantity() - quantity);
        perfumeRepository.save(perfume);
        stockMovementService.record(perfume.getId(), -quantity, "Продажа", "SALE", savedSale.getId(), traderId);

        if (perfume.getStockQuantity() <= perfume.getMinStockQuantity()) {
            telegramBotService.notifyAdmins("Низкий остаток после продажи: " + perfume.getBrand() + " " + perfume.getName() + " — " + perfume.getStockQuantity() + " мл.");
        }
        return lineTotal;
    }

    private BigDecimal createBottleSaleItem(Sale savedSale, Long bottleId, Integer quantity) {
        if (bottleId == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Выберите флакончик для продажи");
        }
        Bottle bottle = bottleRepository.findByIdForUpdate(bottleId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Флакончик не найден: " + bottleId));
        if (bottle.getStatus() != PerfumeStatus.ACTIVE) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Флакончик архивирован: " + bottle.getSku());
        }
        if (bottle.getStockQuantity() < quantity) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Недостаточно флакончиков по SKU " + bottle.getSku());
        }

        BigDecimal unitPrice = MoneyUtils.tenge(bottle.getSalePrice());
        BigDecimal purchasePrice = MoneyUtils.tenge(bottle.getPurchasePrice());
        BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(quantity));

        SaleItem item = new SaleItem();
        item.setSaleId(savedSale.getId());
        item.setItemType(SaleItemType.BOTTLE);
        item.setPerfumeId(null);
        item.setBottleId(bottle.getId());
        item.setQuantity(quantity);
        item.setUnitPrice(unitPrice);
        item.setPurchasePriceAtSale(purchasePrice);
        saleItemRepository.save(item);

        bottle.setStockQuantity(bottle.getStockQuantity() - quantity);
        bottleRepository.save(bottle);
        if (bottle.getStockQuantity() <= bottle.getMinStockQuantity()) {
            telegramBotService.notifyAdmins("Низкий остаток флакончиков после продажи: " + bottle.getName() + " — " + bottle.getStockQuantity() + " шт.");
        }
        return lineTotal;
    }

    private BigDecimal normalizeDiscountAmount(SaleRequest request, BigDecimal grossTotal) {
        if (request.discountAmount() != null) {
            BigDecimal normalized = MoneyUtils.tenge(request.discountAmount());
            if (normalized.compareTo(BigDecimal.ZERO) < 0) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Скидка не может быть отрицательной");
            }
            return normalized;
        }
        BigDecimal legacyPercent = MoneyUtils.tenge(request.discountPercent() == null ? BigDecimal.ZERO : request.discountPercent());
        if (legacyPercent.compareTo(BigDecimal.ZERO) < 0 || legacyPercent.compareTo(new BigDecimal("100.00")) > 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Скидка должна быть от 0% до 100%");
        }
        return grossTotal.multiply(legacyPercent)
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
    }

    private BigDecimal maxDiscountAmount(BigDecimal grossTotal, BigDecimal maxDiscountPercent) {
        return MoneyUtils.tenge(grossTotal.multiply(maxDiscountPercent)
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP));
    }

    private BigDecimal discountPercent(BigDecimal grossTotal, BigDecimal discountAmount) {
        if (grossTotal == null || grossTotal.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        return discountAmount.multiply(new BigDecimal("100"))
                .divide(grossTotal, 2, RoundingMode.HALF_UP);
    }

    private void validateUniqueItems(SaleRequest request) {
        HashSet<String> itemKeys = new HashSet<>();
        for (var item : request.items()) {
            SaleItemType type = resolveItemType(item.itemType(), item.perfumeId(), item.bottleId());
            Long itemId = type == SaleItemType.BOTTLE ? item.bottleId() : item.perfumeId();
            if (!itemKeys.add(type.name() + ":" + itemId)) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Один и тот же товар нельзя передавать в продаже несколькими строками");
            }
        }
    }

    private SaleItemType resolveItemType(SaleItemType requestedType, Long perfumeId, Long bottleId) {
        if (requestedType != null) {
            return requestedType;
        }
        if (bottleId != null) {
            return SaleItemType.BOTTLE;
        }
        return SaleItemType.PERFUME;
    }

    private SaleResponse toResponse(Sale sale) {
        List<SaleItem> items = saleItemRepository.findAllBySaleId(sale.getId());
        List<Long> perfumeIds = items.stream()
                .filter(item -> item.getPerfumeId() != null)
                .map(SaleItem::getPerfumeId)
                .toList();
        List<Long> bottleIds = items.stream()
                .filter(item -> item.getBottleId() != null)
                .map(SaleItem::getBottleId)
                .toList();
        Map<Long, Perfume> perfumesById = perfumeIds.isEmpty()
                ? Map.of()
                : perfumeRepository.findAllById(perfumeIds).stream()
                .collect(Collectors.toMap(Perfume::getId, Function.identity()));
        Map<Long, Bottle> bottlesById = bottleIds.isEmpty()
                ? Map.of()
                : bottleRepository.findAllById(bottleIds).stream()
                .collect(Collectors.toMap(Bottle::getId, Function.identity()));

        CashShift shift = cashShiftRepository.findById(sale.getShiftId()).orElse(null);
        return new SaleResponse(
                sale.getId(),
                sale.getShiftId(),
                shift == null ? null : shift.getDailyShiftNumber(),
                sale.getTraderId(),
                userDisplayName(sale.getTraderId()),
                sale.getPaymentMethod(),
                MoneyUtils.tenge(sale.getGrossAmount()),
                MoneyUtils.tenge(sale.getDiscountPercent()),
                MoneyUtils.tenge(sale.getDiscountAmount()),
                MoneyUtils.tenge(sale.getTotalAmount()),
                sale.getCreatedAt(),
                items.stream()
                        .map(item -> toItemResponse(item, perfumesById.get(item.getPerfumeId()), bottlesById.get(item.getBottleId())))
                        .toList()
        );
    }

    private String shiftLabel(CashShift shift) {
        Integer dailyNumber = shift.getDailyShiftNumber();
        return "Смена №" + (dailyNumber == null ? shift.getId() : dailyNumber);
    }

    private String authenticatedUserDisplayName(AuthenticatedUser user) {
        if (user.fullName() == null || user.fullName().isBlank()) {
            return userDisplayName(user.id());
        }
        return user.fullName();
    }

    private String userDisplayName(Long userId) {
        if (userId == null) {
            return "system";
        }
        return userRepository.findById(userId)
                .map(user -> user.getFullName() == null || user.getFullName().isBlank() ? "#" + userId : user.getFullName())
                .orElse("#" + userId);
    }

    private SaleItemResponse toItemResponse(SaleItem item, Perfume perfume, Bottle bottle) {
        BigDecimal lineTotal = item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
        SaleItemType itemType = item.getItemType() == null ? SaleItemType.PERFUME : item.getItemType();
        if (itemType == SaleItemType.BOTTLE) {
            return new SaleItemResponse(
                    item.getId(),
                    null,
                    "Флакончик",
                    bottle == null ? "Флакончик удалён" : bottle.getName(),
                    bottle == null ? "—" : bottle.getSku(),
                    item.getQuantity(),
                    item.getUnitPrice(),
                    item.getPurchasePriceAtSale(),
                    MoneyUtils.tenge(lineTotal),
                    SaleItemType.BOTTLE,
                    item.getBottleId(),
                    "шт"
            );
        }
        return new SaleItemResponse(
                item.getId(),
                item.getPerfumeId(),
                perfume == null ? null : perfume.getBrand(),
                perfume == null ? null : perfume.getName(),
                perfume == null ? null : perfume.getSku(),
                item.getQuantity(),
                item.getUnitPrice(),
                item.getPurchasePriceAtSale(),
                MoneyUtils.tenge(lineTotal),
                SaleItemType.PERFUME,
                null,
                "мл"
        );
    }
}
