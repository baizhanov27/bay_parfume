package kz.bay.parfume.modules.reports.application;

import kz.bay.parfume.modules.reports.dto.CashShiftReportResponse;
import kz.bay.parfume.modules.cash.domain.CashShift;
import kz.bay.parfume.modules.expenses.domain.Expense;
import kz.bay.parfume.modules.inventory.domain.Perfume;
import kz.bay.parfume.modules.sales.domain.Sale;
import kz.bay.parfume.modules.sales.domain.SaleItem;
import kz.bay.parfume.modules.cash.domain.CashShiftStatus;
import kz.bay.parfume.modules.sales.domain.PaymentMethod;
import kz.bay.parfume.modules.inventory.domain.PerfumeStatus;
import kz.bay.parfume.modules.cash.persistence.CashShiftRepository;
import kz.bay.parfume.modules.expenses.persistence.ExpenseRepository;
import kz.bay.parfume.modules.inventory.persistence.PerfumeRepository;
import kz.bay.parfume.modules.sales.persistence.SaleItemRepository;
import kz.bay.parfume.modules.sales.persistence.SaleRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    @Mock
    private SaleRepository saleRepository;
    @Mock
    private SaleItemRepository saleItemRepository;
    @Mock
    private ExpenseRepository expenseRepository;
    @Mock
    private CashShiftRepository cashShiftRepository;
    @Mock
    private PerfumeRepository perfumeRepository;

    @InjectMocks
    private ReportService reportService;

    @Test
    void getCashShiftReport_calculatesExpectedCashAndDifference() {
        OffsetDateTime openedAt = OffsetDateTime.parse("2026-07-05T09:00:00+06:00");
        OffsetDateTime closedAt = OffsetDateTime.parse("2026-07-05T18:00:00+06:00");
        CashShift shift = new CashShift();
        shift.setId(4L);
        shift.setStatus(CashShiftStatus.CLOSED);
        shift.setOpenedByUserId(1L);
        shift.setClosedByUserId(2L);
        shift.setOpenedAt(openedAt);
        shift.setClosedAt(closedAt);
        shift.setOpeningCash(new BigDecimal("1000"));
        shift.setClosingCash(new BigDecimal("5600"));

        Sale cashSale = sale(10L, 4L, PaymentMethod.CASH, "5000");
        Sale cardSale = sale(11L, 4L, PaymentMethod.CARD, "3000");
        SaleItem item1 = item(10L, 2, "1000");
        SaleItem item2 = item(11L, 1, "1200");
        Expense expense = expense("400");

        when(cashShiftRepository.findById(4L)).thenReturn(Optional.of(shift));
        when(saleRepository.findAllByShiftId(4L)).thenReturn(List.of(cashSale, cardSale));
        when(saleItemRepository.findAllBySaleIdIn(List.of(10L, 11L))).thenReturn(List.of(item1, item2));
        when(expenseRepository.findAllByCashShiftIdOrderByCreatedAtDesc(4L)).thenReturn(List.of(expense));

        CashShiftReportResponse report = reportService.getCashShiftReport(4L);

        assertThat(report.revenue()).isEqualByComparingTo("8000");
        assertThat(report.cashSales()).isEqualByComparingTo("5000");
        assertThat(report.costOfGoods()).isEqualByComparingTo("3200");
        assertThat(report.expenses()).isEqualByComparingTo("400");
        assertThat(report.expectedCash()).isEqualByComparingTo("5600");
        assertThat(report.difference()).isEqualByComparingTo("0");
        assertThat(report.soldItems()).isEqualTo(3);
    }

    @Test
    void getCashShiftReport_includesCashPartOfMixedPayment() {
        CashShift shift = new CashShift();
        shift.setId(4L);
        shift.setStatus(CashShiftStatus.OPEN);
        shift.setOpenedByUserId(1L);
        shift.setOpenedAt(OffsetDateTime.parse("2026-07-05T09:00:00+06:00"));
        shift.setOpeningCash(new BigDecimal("1000"));
        Sale mixedSale = sale(10L, 4L, PaymentMethod.MIXED, "4000");
        mixedSale.setCashAmount(new BigDecimal("1500"));
        mixedSale.setNonCashAmount(new BigDecimal("2500"));
        when(cashShiftRepository.findById(4L)).thenReturn(Optional.of(shift));
        when(saleRepository.findAllByShiftId(4L)).thenReturn(List.of(mixedSale));
        when(saleItemRepository.findAllBySaleIdIn(List.of(10L))).thenReturn(List.of());
        when(expenseRepository.findAllByCashShiftIdOrderByCreatedAtDesc(4L)).thenReturn(List.of());
        when(expenseRepository.findAllByCreatedAtBetweenOrderByCreatedAtDesc(any(OffsetDateTime.class), any(OffsetDateTime.class))).thenReturn(List.of());

        CashShiftReportResponse report = reportService.getCashShiftReport(4L);

        assertThat(report.cashSales()).isEqualByComparingTo("1500");
        assertThat(report.expectedCash()).isEqualByComparingTo("2500");
    }


    @Test
    void getDailyReport_calculatesRevenueExpensesProfitAndSoldItemsByBusinessDay() {
        ReflectionTestUtils.setField(reportService, "businessTimeZone", "Asia/Bishkek");
        LocalDate date = LocalDate.of(2026, 7, 5);
        Sale sale = sale(10L, 4L, PaymentMethod.CASH, "5000");
        SaleItem item = item(10L, 2, "1000");
        Expense expense = expense("400");
        OffsetDateTime start = OffsetDateTime.parse("2026-07-05T00:00:00+06:00");
        OffsetDateTime end = OffsetDateTime.parse("2026-07-06T00:00:00+06:00");
        when(saleRepository.findAllByCreatedAtBetweenOrderByCreatedAtDesc(start, end)).thenReturn(List.of(sale));
        when(saleItemRepository.findAllBySaleIdIn(List.of(10L))).thenReturn(List.of(item));
        when(expenseRepository.findAllByCreatedAtBetweenOrderByCreatedAtDesc(start, end)).thenReturn(List.of(expense));

        var report = reportService.getDailyReport(date);

        assertThat(report.date()).isEqualTo(date);
        assertThat(report.salesCount()).isEqualTo(1L);
        assertThat(report.revenue()).isEqualByComparingTo("5000");
        assertThat(report.costOfGoods()).isEqualByComparingTo("2000");
        assertThat(report.expenses()).isEqualByComparingTo("400");
        assertThat(report.grossProfit()).isEqualByComparingTo("3000");
        assertThat(report.profit()).isEqualByComparingTo("2600");
        assertThat(report.soldItems()).isEqualTo(2);
    }

    @Test
    void getCashShiftReport_fallsBackToDateRangeExpensesWhenShiftExpensesAreEmpty() {
        OffsetDateTime openedAt = OffsetDateTime.parse("2026-07-05T09:00:00+06:00");
        OffsetDateTime closedAt = OffsetDateTime.parse("2026-07-05T18:00:00+06:00");
        CashShift shift = new CashShift();
        shift.setId(4L);
        shift.setStatus(CashShiftStatus.CLOSED);
        shift.setOpenedByUserId(1L);
        shift.setClosedByUserId(2L);
        shift.setOpenedAt(openedAt);
        shift.setClosedAt(closedAt);
        shift.setOpeningCash(new BigDecimal("1000"));
        shift.setClosingCash(new BigDecimal("5600"));
        Sale cashSale = sale(10L, 4L, PaymentMethod.CASH, "5000");
        Expense expense = expense("400");
        when(cashShiftRepository.findById(4L)).thenReturn(Optional.of(shift));
        when(saleRepository.findAllByShiftId(4L)).thenReturn(List.of(cashSale));
        when(saleItemRepository.findAllBySaleIdIn(List.of(10L))).thenReturn(List.of(item(10L, 2, "1000")));
        when(expenseRepository.findAllByCashShiftIdOrderByCreatedAtDesc(4L)).thenReturn(List.of());
        when(expenseRepository.findAllByCreatedAtBetweenOrderByCreatedAtDesc(openedAt, closedAt)).thenReturn(List.of(expense));

        CashShiftReportResponse report = reportService.getCashShiftReport(4L);

        assertThat(report.expenses()).isEqualByComparingTo("400");
        assertThat(report.expectedCash()).isEqualByComparingTo("5600");
        assertThat(report.difference()).isEqualByComparingTo("0");
    }

    @Test
    void getLowStockReport_returnsOnlyRepositoryLowStockPerfumes() {
        Perfume perfume = new Perfume();
        perfume.setId(3L);
        perfume.setBrand("BAY");
        perfume.setName("Noir");
        perfume.setVolumeMl(50);
        perfume.setSku("BAY-001");
        perfume.setPurchasePrice(new BigDecimal("1000"));
        perfume.setSalePrice(new BigDecimal("2500"));
        perfume.setStockQuantity(1);
        perfume.setMinStockQuantity(2);
        perfume.setStatus(PerfumeStatus.ACTIVE);
        when(perfumeRepository.findLowStockActivePerfumes()).thenReturn(List.of(perfume));

        var report = reportService.getLowStockReport();

        assertThat(report).hasSize(1);
        assertThat(report.getFirst().sku()).isEqualTo("BAY-001");
        assertThat(report.getFirst().stockQuantity()).isEqualTo(1);
    }

    private Sale sale(Long id, Long shiftId, PaymentMethod method, String total) {
        Sale sale = new Sale();
        sale.setId(id);
        sale.setShiftId(shiftId);
        sale.setTraderId(1L);
        sale.setPaymentMethod(method);
        sale.setGrossAmount(new BigDecimal(total));
        sale.setDiscountPercent(BigDecimal.ZERO);
        sale.setDiscountAmount(BigDecimal.ZERO);
        sale.setTotalAmount(new BigDecimal(total));
        sale.setCreatedAt(OffsetDateTime.now());
        return sale;
    }

    private SaleItem item(Long saleId, int quantity, String purchasePrice) {
        SaleItem item = new SaleItem();
        item.setSaleId(saleId);
        item.setPerfumeId(1L);
        item.setQuantity(quantity);
        item.setUnitPrice(new BigDecimal("2500"));
        item.setPurchasePriceAtSale(new BigDecimal(purchasePrice));
        return item;
    }

    private Expense expense(String amount) {
        Expense expense = new Expense();
        expense.setTitle("Расход");
        expense.setCategory("Операционный");
        expense.setAmount(new BigDecimal(amount));
        expense.setCreatedByUserId(1L);
        expense.setCreatedAt(OffsetDateTime.now());
        return expense;
    }
}
