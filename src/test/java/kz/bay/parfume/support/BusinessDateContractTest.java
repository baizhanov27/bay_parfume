package kz.bay.parfume.support;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.boot.test.mock.mockito.MockBean;
import kz.bay.parfume.modules.cash.application.CashShiftService;
import kz.bay.parfume.modules.cash.dto.OpenShiftRequest;
import kz.bay.parfume.modules.settings.application.SettingsService;
import java.math.BigDecimal;
import java.time.*;
import static org.assertj.core.api.Assertions.*;
@Import({CashShiftService.class,SettingsService.class})
@TestPropertySource(properties="app.business-time-zone=America/New_York")
class BusinessDateContractTest extends PostgresIntegrationTest {
    @Autowired CashShiftService cash;
    @Autowired SettingsService settings;
    @MockBean kz.bay.parfume.modules.reports.application.ReportService report;
    @MockBean kz.bay.parfume.shared.notification.NotificationGateway notifications;
    @MockBean kz.bay.parfume.modules.audit.application.AuditLogService audit;
    @Test void configuredZoneIsExposedAndUsedForDateAndNextShiftNumber() {
        Long owner=user("ADMIN");actor(owner);
        LocalDate date=LocalDate.now(ZoneId.of("America/New_York"));
        jdbc.update("insert into cash_shifts(opened_by_user_id,closed_by_user_id,status,opening_cash,closing_cash,opened_at,closed_at,business_date,daily_shift_number) values (?,?,'CLOSED',0,0,now()-interval '2 hours',now()-interval '1 hour',?,7)",owner,owner,date);
        var shift=cash.open(new OpenShiftRequest(BigDecimal.ZERO));
        assertThat(shift.dailyShiftNumber()).isEqualTo(8);
        assertThat(jdbc.queryForObject("select business_date from cash_shifts where id=?",LocalDate.class,shift.id())).isEqualTo(date);
        assertThat(settings.getSalesSettings().businessTimeZone()).isEqualTo("America/New_York");
    }
}
