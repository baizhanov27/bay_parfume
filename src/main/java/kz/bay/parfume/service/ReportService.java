package kz.bay.parfume.service;

import kz.bay.parfume.dto.perfume.PerfumeResponse;
import kz.bay.parfume.dto.report.CashShiftReportResponse;
import kz.bay.parfume.dto.report.DailyReportResponse;
import kz.bay.parfume.entity.cash.CashShift;
import kz.bay.parfume.entity.expense.Expense;
import kz.bay.parfume.entity.sale.Sale;
import kz.bay.parfume.entity.sale.SaleItem;
import kz.bay.parfume.enums.PaymentMethod;
import kz.bay.parfume.exception.ApiException;
import kz.bay.parfume.repository.CashShiftRepository;
import kz.bay.parfume.repository.ExpenseRepository;
import kz.bay.parfume.repository.PerfumeRepository;
import kz.bay.parfume.repository.SaleItemRepository;
import kz.bay.parfume.repository.SaleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReportService {

    private final SaleRepository saleRepository;
    private final SaleItemRepository saleItemRepository;
    private final ExpenseRepository expenseRepository;
    private final CashShiftRepository cashShiftRepository;
    private final PerfumeRepository perfumeRepository;

    @Value("${app.business-time-zone:Asia/Bishkek}")
    private String businessTimeZone;

    @Transactional(readOnly = true)
    public DailyReportResponse getDailyReport(LocalDate date) {
        ZoneId zoneId = ZoneId.of(businessTimeZone);
        OffsetDateTime start = date.atStartOfDay(zoneId).toOffsetDateTime();
        OffsetDateTime end = date.plusDays(1).atStartOfDay(zoneId).toOffsetDateTime();

        List<Sale> sales = saleRepository.findAllByCreatedAtBetweenOrderByCreatedAtDesc(start, end);
        List<Long> saleIds = sales.stream().map(Sale::getId).toList();
        List<SaleItem> items = saleIds.isEmpty() ? List.of() : saleItemRepository.findAllBySaleIdIn(saleIds);
        List<Expense> expenses = expenseRepository.findAllByCreatedAtBetweenOrderByCreatedAtDesc(start, end);

        BigDecimal revenue = sales.stream()
                .map(Sale::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal expenseTotal = expenses.stream()
                .map(Expense::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal costOfGoods = items.stream()
                .map(item -> item.getPurchasePriceAtSale().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal grossProfit = revenue.subtract(costOfGoods);
        int soldItems = items.stream()
                .mapToInt(SaleItem::getQuantity)
                .sum();

        return new DailyReportResponse(
                date,
                (long) sales.size(),
                revenue,
                costOfGoods,
                expenseTotal,
                grossProfit,
                grossProfit.subtract(expenseTotal),
                soldItems
        );
    }
    @Transactional(readOnly = true)
    public CashShiftReportResponse getCashShiftReport(Long shiftId) {
        CashShift shift = cashShiftRepository.findById(shiftId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Кассовая смена не найдена"));

        OffsetDateTime start = shift.getOpenedAt();
        OffsetDateTime end = shift.getClosedAt() == null ? OffsetDateTime.now() : shift.getClosedAt();

        List<Sale> sales = saleRepository.findAllByShiftId(shiftId);
        List<Long> saleIds = sales.stream().map(Sale::getId).toList();
        List<SaleItem> items = saleIds.isEmpty() ? List.of() : saleItemRepository.findAllBySaleIdIn(saleIds);
        List<Expense> expenses = expenseRepository.findAllByCashShiftIdOrderByCreatedAtDesc(shiftId);
        if (expenses.isEmpty()) {
            expenses = expenseRepository.findAllByCreatedAtBetweenOrderByCreatedAtDesc(start, end);
        }

        BigDecimal revenue = sales.stream()
                .map(Sale::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal cashSales = sales.stream()
                .filter(sale -> sale.getPaymentMethod() == PaymentMethod.CASH)
                .map(Sale::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal expenseTotal = expenses.stream()
                .map(Expense::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal costOfGoods = items.stream()
                .map(item -> item.getPurchasePriceAtSale().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal grossProfit = revenue.subtract(costOfGoods);
        int soldItems = items.stream()
                .mapToInt(SaleItem::getQuantity)
                .sum();
        BigDecimal expectedCash = shift.getOpeningCash().add(cashSales).subtract(expenseTotal);
        BigDecimal difference = shift.getClosingCash() == null ? null : shift.getClosingCash().subtract(expectedCash);

        return new CashShiftReportResponse(
                shift.getId(),
                shift.getStatus(),
                shift.getOpenedByUserId(),
                shift.getClosedByUserId(),
                shift.getOpenedAt(),
                shift.getClosedAt(),
                (long) sales.size(),
                soldItems,
                shift.getOpeningCash(),
                cashSales,
                revenue,
                costOfGoods,
                expenseTotal,
                grossProfit,
                grossProfit.subtract(expenseTotal),
                expectedCash,
                shift.getClosingCash(),
                difference
        );
    }

    @Transactional(readOnly = true)
    public List<PerfumeResponse> getLowStockReport() {
        return perfumeRepository.findLowStockActivePerfumes().stream()
                .map(perfume -> new PerfumeResponse(
                        perfume.getId(),
                        perfume.getBrand(),
                        perfume.getName(),
                        perfume.getVolumeMl(),
                        perfume.getSku(),
                        perfume.getPurchasePrice(),
                        perfume.getSalePrice(),
                        perfume.getStockQuantity(),
                        perfume.getMinStockQuantity(),
                        perfume.getMaxSaleVolumeMl(),
                        perfume.getStatus()
                ))
                .toList();
    }

}
