package kz.bay.parfume.service;

import kz.bay.parfume.dto.sale.SaleRequest;
import kz.bay.parfume.dto.sale.SaleResponse;
import kz.bay.parfume.entity.cash.CashShift;
import kz.bay.parfume.entity.perfume.Perfume;
import kz.bay.parfume.entity.sale.Sale;
import kz.bay.parfume.entity.sale.SaleItem;
import kz.bay.parfume.enums.CashShiftStatus;
import kz.bay.parfume.enums.PerfumeStatus;
import kz.bay.parfume.exception.ApiException;
import kz.bay.parfume.repository.CashShiftRepository;
import kz.bay.parfume.repository.PerfumeRepository;
import kz.bay.parfume.repository.SaleItemRepository;
import kz.bay.parfume.repository.SaleRepository;
import kz.bay.parfume.security.SecurityUtils;
import kz.bay.parfume.util.MoneyUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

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

    @Transactional(readOnly = true)
    public List<SaleResponse> findAll() {
        return saleRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public SaleResponse create(SaleRequest request) {
        CashShift shift = cashShiftRepository.findById(request.shiftId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Кассовая смена не найдена"));
        if (shift.getStatus() != CashShiftStatus.OPEN) {
            throw new ApiException(HttpStatus.CONFLICT, "Продажу можно провести только в открытой смене");
        }

        Long traderId = SecurityUtils.requireCurrentUserId();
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
            if (perfume.getStockQuantity() < itemRequest.quantity()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Недостаточно остатка по SKU " + perfume.getSku());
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
                telegramBotService.notifyAdmins("Низкий остаток после продажи: " + perfume.getBrand() + " " + perfume.getName() + " — " + perfume.getStockQuantity() + " шт.");
            }
        }

        savedSale.setTotalAmount(MoneyUtils.tenge(total));
        Sale completedSale = saleRepository.save(savedSale);

        auditLogService.log(traderId, "SALE_CREATED", "SALE", completedSale.getId(), "shiftId=" + shift.getId() + "; total=" + completedSale.getTotalAmount());
        telegramBotService.notifyAdmins("Проведена продажа в смене №" + request.shiftId() + " на сумму " + completedSale.getTotalAmount());
        return toResponse(completedSale);
    }

    private SaleResponse toResponse(Sale sale) {
        return new SaleResponse(
                sale.getId(),
                sale.getShiftId(),
                sale.getTraderId(),
                sale.getPaymentMethod(),
                sale.getTotalAmount(),
                sale.getCreatedAt()
        );
    }
}
