package kz.bay.parfume.modules.reports.application;

import kz.bay.parfume.modules.inventory.dto.PerfumeResponse;
import kz.bay.parfume.modules.reports.dto.CashShiftReportResponse;
import kz.bay.parfume.modules.reports.dto.DailyReportResponse;
import kz.bay.parfume.modules.reports.dto.PaymentBreakdownResponse;
import kz.bay.parfume.modules.reports.dto.PeriodBreakdownResponse;
import kz.bay.parfume.modules.reports.dto.PeriodReportResponse;
import kz.bay.parfume.modules.reports.dto.TopPerfumeResponse;
import kz.bay.parfume.modules.cash.domain.CashShift;
import kz.bay.parfume.modules.expenses.domain.Expense;
import kz.bay.parfume.modules.sales.domain.Sale;
import kz.bay.parfume.modules.sales.domain.SaleItem;
import kz.bay.parfume.modules.inventory.domain.Perfume;
import kz.bay.parfume.modules.sales.domain.PaymentMethod;
import kz.bay.parfume.modules.sales.domain.SaleItemType;
import kz.bay.parfume.shared.exception.ApiException;
import kz.bay.parfume.modules.cash.persistence.CashShiftRepository;
import kz.bay.parfume.modules.expenses.persistence.ExpenseRepository;
import kz.bay.parfume.modules.inventory.persistence.PerfumeRepository;
import kz.bay.parfume.modules.sales.persistence.SaleItemRepository;
import kz.bay.parfume.modules.sales.persistence.SaleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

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
                .filter(item -> item.getItemType() == null || item.getItemType() == SaleItemType.PERFUME)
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
    public PeriodReportResponse getPeriodReport(LocalDate from, LocalDate to) {
        if (from == null || to == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Период отчёта обязателен");
        }
        if (to.isBefore(from)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Дата окончания не может быть раньше даты начала");
        }
        if (from.plusYears(1).isBefore(to)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Период отчёта не должен быть больше одного года");
        }

        ZoneId zoneId = ZoneId.of(businessTimeZone);
        OffsetDateTime start = from.atStartOfDay(zoneId).toOffsetDateTime();
        OffsetDateTime end = to.plusDays(1).atStartOfDay(zoneId).toOffsetDateTime();

        List<Sale> sales = saleRepository.findAllByCreatedAtBetweenOrderByCreatedAtDesc(start, end);
        List<Long> saleIds = sales.stream().map(Sale::getId).toList();
        List<SaleItem> items = saleIds.isEmpty() ? List.of() : saleItemRepository.findAllBySaleIdIn(saleIds);
        List<Expense> expenses = expenseRepository.findAllByCreatedAtBetweenOrderByCreatedAtDesc(start, end);

        BigDecimal revenue = sales.stream()
                .map(Sale::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal discounts = sales.stream()
                .map(Sale::getDiscountAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal expenseTotal = expenses.stream()
                .map(Expense::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal costOfGoods = items.stream()
                .map(item -> item.getPurchasePriceAtSale().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal grossProfit = revenue.subtract(costOfGoods);
        BigDecimal profit = grossProfit.subtract(expenseTotal);
        int soldItems = items.stream()
                .filter(item -> item.getItemType() == null || item.getItemType() == SaleItemType.PERFUME)
                .mapToInt(SaleItem::getQuantity)
                .sum();
        BigDecimal averageReceipt = sales.isEmpty()
                ? BigDecimal.ZERO
                : revenue.divide(BigDecimal.valueOf(sales.size()), 2, java.math.RoundingMode.HALF_UP);

        return new PeriodReportResponse(
                from,
                to,
                (long) sales.size(),
                soldItems,
                revenue,
                discounts,
                costOfGoods,
                expenseTotal,
                grossProfit,
                profit,
                averageReceipt,
                paymentBreakdown(sales),
                topPerfumes(items),
                dailyBreakdown(from, to, zoneId, sales, items, expenses)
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
                .map(this::cashAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal expenseTotal = expenses.stream()
                .map(Expense::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal costOfGoods = items.stream()
                .map(item -> item.getPurchasePriceAtSale().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal grossProfit = revenue.subtract(costOfGoods);
        int soldItems = items.stream()
                .filter(item -> item.getItemType() == null || item.getItemType() == SaleItemType.PERFUME)
                .mapToInt(SaleItem::getQuantity)
                .sum();
        int soldBottles = items.stream()
                .filter(item -> item.getItemType() == SaleItemType.BOTTLE)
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
                soldBottles,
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
                        perfume.getStatus(),
                        perfume.getImageDataUrl()
                ))
                .toList();
    }


    private List<PaymentBreakdownResponse> paymentBreakdown(List<Sale> sales) {
        return sales.stream()
                .collect(Collectors.groupingBy(Sale::getPaymentMethod, LinkedHashMap::new, Collectors.toList()))
                .entrySet()
                .stream()
                .map(entry -> new PaymentBreakdownResponse(
                        entry.getKey().name(),
                        paymentTitle(entry.getKey()),
                        entry.getValue().stream().map(Sale::getTotalAmount).reduce(BigDecimal.ZERO, BigDecimal::add),
                        (long) entry.getValue().size()
                ))
                .toList();
    }

    private BigDecimal cashAmount(Sale sale) {
        if (sale.getCashAmount() != null) {
            return sale.getCashAmount();
        }
        return sale.getPaymentMethod() == PaymentMethod.CASH ? sale.getTotalAmount() : BigDecimal.ZERO;
    }

    private List<TopPerfumeResponse> topPerfumes(List<SaleItem> items) {
        if (items.isEmpty()) {
            return List.of();
        }
        Map<Long, List<SaleItem>> grouped = items.stream()
                .filter(item -> item.getItemType() == null || item.getItemType() == SaleItemType.PERFUME)
                .filter(item -> item.getPerfumeId() != null)
                .collect(Collectors.groupingBy(SaleItem::getPerfumeId));
        if (grouped.isEmpty()) {
            return List.of();
        }
        Map<Long, Perfume> perfumes = perfumeRepository.findAllById(grouped.keySet()).stream()
                .collect(Collectors.toMap(Perfume::getId, Function.identity()));
        return grouped.entrySet().stream()
                .map(entry -> {
                    Integer sold = entry.getValue().stream().mapToInt(SaleItem::getQuantity).sum();
                    BigDecimal revenue = entry.getValue().stream()
                            .map(item -> item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    Perfume perfume = perfumes.get(entry.getKey());
                    return new TopPerfumeResponse(
                            entry.getKey(),
                            perfume == null ? "—" : perfume.getBrand(),
                            perfume == null ? "Парфюм удалён" : perfume.getName(),
                            perfume == null ? "—" : perfume.getSku(),
                            sold,
                            revenue
                    );
                })
                .sorted(Comparator.comparing(TopPerfumeResponse::revenue).reversed())
                .toList();
    }

    private List<PeriodBreakdownResponse> dailyBreakdown(LocalDate from, LocalDate to, ZoneId zoneId, List<Sale> sales, List<SaleItem> items, List<Expense> expenses) {
        Map<Long, Sale> salesById = sales.stream().collect(Collectors.toMap(Sale::getId, Function.identity()));
        Map<LocalDate, List<Sale>> salesByDate = sales.stream().collect(Collectors.groupingBy(sale -> sale.getCreatedAt().atZoneSameInstant(zoneId).toLocalDate()));
        Map<LocalDate, List<Expense>> expensesByDate = expenses.stream().collect(Collectors.groupingBy(expense -> expense.getCreatedAt().atZoneSameInstant(zoneId).toLocalDate()));
        Map<LocalDate, List<SaleItem>> itemsByDate = new HashMap<>();
        for (SaleItem item : items) {
            Sale sale = salesById.get(item.getSaleId());
            if (sale == null) continue;
            LocalDate date = sale.getCreatedAt().atZoneSameInstant(zoneId).toLocalDate();
            itemsByDate.computeIfAbsent(date, ignored -> new ArrayList<>()).add(item);
        }

        List<PeriodBreakdownResponse> result = new ArrayList<>();
        for (LocalDate date = from; !date.isAfter(to); date = date.plusDays(1)) {
            List<Sale> daySales = salesByDate.getOrDefault(date, List.of());
            List<SaleItem> dayItems = itemsByDate.getOrDefault(date, List.of());
            List<Expense> dayExpenses = expensesByDate.getOrDefault(date, List.of());
            BigDecimal revenue = daySales.stream().map(Sale::getTotalAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal expenseTotal = dayExpenses.stream().map(Expense::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal cost = dayItems.stream()
                    .map(item -> item.getPurchasePriceAtSale().multiply(BigDecimal.valueOf(item.getQuantity())))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            result.add(new PeriodBreakdownResponse(
                    date,
                    (long) daySales.size(),
                    revenue,
                    expenseTotal,
                    revenue.subtract(cost).subtract(expenseTotal),
                    dayItems.stream()
                            .filter(item -> item.getItemType() == null || item.getItemType() == SaleItemType.PERFUME)
                            .mapToInt(SaleItem::getQuantity)
                            .sum()
            ));
        }
        return result;
    }

    private String paymentTitle(PaymentMethod method) {
        return switch (method) {
            case CASH -> "Наличные";
            case CARD -> "Карта";
            case TRANSFER -> "Перевод";
            case MIXED -> "Смешанная оплата";
        };
    }

}
