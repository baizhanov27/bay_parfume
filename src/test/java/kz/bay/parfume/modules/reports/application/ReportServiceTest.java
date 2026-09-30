package kz.bay.parfume.modules.reports.application;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import kz.bay.parfume.modules.cash.persistence.CashShiftRepository;
import kz.bay.parfume.modules.cash.domain.CashShift;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import static org.assertj.core.api.Assertions.*;
class ReportServiceTest {
    JdbcTemplate jdbc=mock(JdbcTemplate.class);CashShiftRepository shifts=mock(CashShiftRepository.class);
    ReportService service=new ReportService(jdbc,shifts);
    void totals(String cash){
        when(jdbc.queryForMap(startsWith("select count"),any(Object[].class))).thenReturn(Map.of("n",2L,"revenue",new BigDecimal("8000"),"discounts",BigDecimal.ZERO,"cash",new BigDecimal(cash)));
        when(jdbc.queryForMap(startsWith("select coalesce"),any(Object[].class))).thenReturn(Map.of("cost",new BigDecimal("3200"),"perfume",3L,"bottles",2L));
        when(jdbc.queryForObject(anyString(),eq(BigDecimal.class),any(Object[].class))).thenReturn(new BigDecimal("400"));
    }
    @Test void closedShiftTotalDifferenceAndCost(){totals("5000");CashShift s=new CashShift();s.setId(4L);s.setOpeningCash(new BigDecimal("1000"));s.setClosingCash(new BigDecimal("8600"));when(shifts.findById(4L)).thenReturn(Optional.of(s));var r=service.getCashShiftReport(4L);assertThat(r.expectedCash()).isEqualByComparingTo("8600");assertThat(r.difference()).isZero();assertThat(r.costOfGoods()).isEqualByComparingTo("3200");assertThat(r.soldItems()).isEqualTo(3);assertThat(r.soldBottles()).isEqualTo(2);}
    @Test void allPaymentMethodsContributeToExpectedBalance(){totals("1500");CashShift s=new CashShift();s.setId(4L);s.setOpeningCash(new BigDecimal("1000"));when(shifts.findById(4L)).thenReturn(Optional.of(s));assertThat(service.getCashShiftReport(4L).expectedCash()).isEqualByComparingTo("8600");}
    @Test void negativeExpectedBalanceUsesExpectedMinusActual() {
        totals("0");
        when(jdbc.queryForMap(startsWith("select count"),any(Object[].class))).thenReturn(Map.of("n",1L,"revenue",new BigDecimal("1520"),"discounts",BigDecimal.ZERO,"cash",BigDecimal.ZERO));
        when(jdbc.queryForObject(anyString(),eq(BigDecimal.class),any(Object[].class))).thenReturn(new BigDecimal("11000"));
        CashShift shift=new CashShift();shift.setId(4L);shift.setOpeningCash(BigDecimal.ZERO);shift.setClosingCash(new BigDecimal("1500"));
        when(shifts.findById(4L)).thenReturn(Optional.of(shift));
        var report=service.getCashShiftReport(4L);
        assertThat(report.expectedCash()).isEqualByComparingTo("-9480");
        assertThat(report.difference()).isEqualByComparingTo("-10980");
    }
    @Test void dailyUsesHalfOpenBusinessBounds(){totals("5000");org.springframework.test.util.ReflectionTestUtils.setField(service,"businessTimeZone","Asia/Bishkek");var date=LocalDate.of(2026,7,5);var r=service.getDailyReport(date);assertThat(r.profit()).isEqualByComparingTo("4400");verify(jdbc).queryForMap(startsWith("select count"),eq(date.atStartOfDay(java.time.ZoneId.of("Asia/Bishkek")).toOffsetDateTime()),eq(date.plusDays(1).atStartOfDay(java.time.ZoneId.of("Asia/Bishkek")).toOffsetDateTime()));}
    @Test void rejectsInvalidAndUnboundedPeriodBeforeQueries(){assertThatThrownBy(()->service.getPeriodReport(LocalDate.of(2020,1,1),LocalDate.of(2026,1,1))).isInstanceOf(kz.bay.parfume.shared.exception.ApiException.class);verifyNoInteractions(jdbc);}
}
