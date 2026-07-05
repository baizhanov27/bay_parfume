package kz.bay.parfume.service;

import kz.bay.parfume.dto.sale.SaleItemResponse;
import kz.bay.parfume.dto.sale.SaleRequest;
import kz.bay.parfume.dto.sale.SaleResponse;
import kz.bay.parfume.entity.cash.CashShift;
import kz.bay.parfume.entity.perfume.Perfume;
import kz.bay.parfume.entity.sale.Sale;
import kz.bay.parfume.entity.sale.SaleItem;
import kz.bay.parfume.enums.CashShiftStatus;
import kz.bay.parfume.enums.PerfumeStatus;
import kz.bay.parfume.enums.Role;
import kz.bay.parfume.exception.ApiException;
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
import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SaleService {

    private final SaleRepository saleRepository;
    private final SaleItemRepository saleItemRepository;
    private final CashShiftRepository cashShiftRepository;
    private final PerfumeRepository perfumeRepository;
    private final TelegramBotService telegramBotService;
    private final AuditLogService auditLogService;
    private final StockMovementService stockMovementService;
    private final UserRepository userRepository;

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
        validateUniquePerfumes(request);
        CashShift shift = cashShiftRepository.findById(request.shiftId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Кассовая смена не найдена"));
        if (shift.getStatus() != CashShiftStatus.OPEN) {
            throw new ApiException(HttpStatus.CONFLICT, "Продажу можно провести только в открытой смене");
        }

        AuthenticatedUser currentUser = SecurityUtils.requireCurrentUser();
        if (currentUser.role() == Role.TRADER && !currentUser.id().equals(shift.getOpenedByUserId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "TRADER может проводить продажи только в своей кассовой смене");
        }

        Long traderId = currentUser.id();
        BigDecimal total = BigDecimal.ZERO;

        Sale sale = new Sale();
        sale.setShiftId(shift.getId());
        sale.setTraderId(traderId);
        sale.setPaymentMethod(request.paymentMethod());
        sale.setTotalAmount(BigDecimal.ZERO);
        sale.setCreatedAt(OffsetDateTime.now());
        Sale savedSale = saleRepository.save(sale);

        for (var itemRequest : request.items()) {
            Perfume perfume = perfumeRepository.findByIdForUpdate(itemRequest.perfumeId())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Парфюм не найден: " + itemRequest.perfumeId()));
            if (perfume.getStatus() != PerfumeStatus.ACTIVE) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Парфюм архивирован: " + perfume.getSku());
            }
            int maxSaleVolumeMl = perfume.getMaxSaleVolumeMl() == null ? 5000 : perfume.getMaxSaleVolumeMl();
            if (itemRequest.quantity() > maxSaleVolumeMl) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "За одну продажу можно списать максимум " + maxSaleVolumeMl + " мл по SKU " + perfume.getSku());
            }
            if (perfume.getStockQuantity() < itemRequest.quantity()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Недостаточно остатка в мл по SKU " + perfume.getSku());
            }

            BigDecimal unitPrice = MoneyUtils.tenge(perfume.getSalePrice());
            BigDecimal purchasePrice = MoneyUtils.tenge(perfume.getPurchasePrice());
            BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(itemRequest.quantity()));
            total = total.add(lineTotal);

            SaleItem item = new SaleItem();
            item.setSaleId(savedSale.getId());
            item.setPerfumeId(perfume.getId());
            item.setQuantity(itemRequest.quantity());
            item.setUnitPrice(unitPrice);
            item.setPurchasePriceAtSale(purchasePrice);
            saleItemRepository.save(item);

            perfume.setStockQuantity(perfume.getStockQuantity() - itemRequest.quantity());
            perfumeRepository.save(perfume);
            stockMovementService.record(perfume.getId(), -itemRequest.quantity(), "Продажа", "SALE", savedSale.getId(), traderId);

            if (perfume.getStockQuantity() <= perfume.getMinStockQuantity()) {
                telegramBotService.notifyAdmins("Низкий остаток после продажи: " + perfume.getBrand() + " " + perfume.getName() + " — " + perfume.getStockQuantity() + " мл.");
            }
        }

        savedSale.setTotalAmount(MoneyUtils.tenge(total));
        Sale completedSale = saleRepository.save(savedSale);

        auditLogService.log(traderId, "SALE_CREATED", "SALE", completedSale.getId(), "shiftId=" + shift.getId() + "; total=" + completedSale.getTotalAmount());
        telegramBotService.notifyAdmins("Проведена продажа. " + shiftLabel(shift)
                + ", продавец: " + authenticatedUserDisplayName(currentUser)
                + ", сумма: " + completedSale.getTotalAmount() + " ⃀");
        return toResponse(completedSale);
    }

    private void validateUniquePerfumes(SaleRequest request) {
        HashSet<Long> perfumeIds = new HashSet<>();
        for (var item : request.items()) {
            if (!perfumeIds.add(item.perfumeId())) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Один и тот же парфюм нельзя передавать в продаже несколькими строками");
            }
        }
    }

    private SaleResponse toResponse(Sale sale) {
        List<SaleItem> items = saleItemRepository.findAllBySaleId(sale.getId());
        Map<Long, Perfume> perfumesById = perfumeRepository.findAllById(
                        items.stream().map(SaleItem::getPerfumeId).toList()
                ).stream()
                .collect(Collectors.toMap(Perfume::getId, Function.identity()));

        CashShift shift = cashShiftRepository.findById(sale.getShiftId()).orElse(null);
        return new SaleResponse(
                sale.getId(),
                sale.getShiftId(),
                shift == null ? null : shift.getDailyShiftNumber(),
                sale.getTraderId(),
                userDisplayName(sale.getTraderId()),
                sale.getPaymentMethod(),
                sale.getTotalAmount(),
                sale.getCreatedAt(),
                items.stream()
                        .map(item -> toItemResponse(item, perfumesById.get(item.getPerfumeId())))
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

    private SaleItemResponse toItemResponse(SaleItem item, Perfume perfume) {
        BigDecimal lineTotal = item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
        return new SaleItemResponse(
                item.getId(),
                item.getPerfumeId(),
                perfume == null ? null : perfume.getBrand(),
                perfume == null ? null : perfume.getName(),
                perfume == null ? null : perfume.getSku(),
                item.getQuantity(),
                item.getUnitPrice(),
                item.getPurchasePriceAtSale(),
                MoneyUtils.tenge(lineTotal)
        );
    }
}
