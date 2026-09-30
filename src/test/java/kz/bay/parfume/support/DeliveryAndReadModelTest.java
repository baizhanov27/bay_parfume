package kz.bay.parfume.support;
import kz.bay.parfume.integration.telegram.application.*;
import kz.bay.parfume.integration.telegram.dto.TelegramUpdate;
import kz.bay.parfume.modules.audit.application.AuditLogService;
import kz.bay.parfume.modules.identity.application.AuthService;
import kz.bay.parfume.modules.identity.dto.LoginRequest;
import kz.bay.parfume.modules.workspace.application.WorkspaceReadService;
import kz.bay.parfume.modules.reports.application.ReportService;
import kz.bay.parfume.shared.exception.ApiException;
import org.springframework.context.annotation.*;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.support.TransactionTemplate;
import org.junit.jupiter.api.*;
import java.util.*;
import java.math.BigDecimal;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
@Import({TelegramOutbox.class,TelegramOutboxWorker.class,TelegramPayloadCipher.class,TelegramInbox.class,TelegramRecoveryService.class,AuditLogService.class,AuthService.class,WorkspaceReadService.class,ReportService.class,DeliveryAndReadModelTest.Config.class})
@TestPropertySource(properties={"app.telegram.outbox-enabled=false","app.jwt.secret=isolated-test-key-never-used-outside-tests"})
class DeliveryAndReadModelTest extends PostgresIntegrationTest {
    @TestConfiguration static class Config {@Bean com.fasterxml.jackson.databind.ObjectMapper mapper(){return new com.fasterxml.jackson.databind.ObjectMapper().findAndRegisterModules();}}
    @org.springframework.boot.test.mock.mockito.SpyBean org.springframework.jdbc.core.JdbcTemplate observedJdbc;
    @Autowired TelegramOutbox outbox;@Autowired TelegramOutboxWorker worker;@Autowired TelegramInbox inbox;@Autowired TelegramRecoveryService recovery;
    @Autowired TelegramPayloadCipher cipher;@Autowired AuthService auth;@Autowired WorkspaceReadService reads;@Autowired ReportService reports;
    @MockBean TelegramTransport transport;@MockBean TelegramUpdateRouter router;
    @MockBean org.springframework.security.crypto.password.PasswordEncoder passwords;
    @MockBean kz.bay.parfume.platform.security.JwtService jwt;
    @MockBean kz.bay.parfume.shared.notification.NotificationGateway notifications;
    @BeforeEach void clean(){jdbc.execute("truncate notification_outbox,telegram_inbox,telegram_inbox_failures,users,perfumes,bottles,audit_log cascade");jdbc.update("update telegram_poll_cursor set next_offset=null");}
    @Test void outboxCommitsWithBusinessAndNeverSendsOnRollback(){
        var tx=new TransactionTemplate(manager);
        assertThatThrownBy(()->tx.executeWithoutResult(s->{outbox.enqueue(Map.of("text","setup-secret"));throw new IllegalStateException();})).isInstanceOf(IllegalStateException.class);
        assertThat(jdbc.queryForObject("select count(*) from notification_outbox",Integer.class)).isZero();verifyNoInteractions(transport);
        tx.executeWithoutResult(s->{outbox.enqueue(Map.of("text","setup-secret"));verifyNoInteractions(transport);});
        assertThat(jdbc.queryForObject("select payload from notification_outbox",String.class)).doesNotContain("setup-secret");
        worker.deliver();verify(transport).send(Map.of("text","setup-secret"));assertThat(jdbc.queryForObject("select status from notification_outbox",String.class)).isEqualTo("DELIVERED");assertThat(jdbc.queryForObject("select payload from notification_outbox",String.class)).isNull();
    }
    @Test void retriesAreBoundedAndAdminCanRecoverWithoutExposingPayload(){
        outbox.enqueue(Map.of("text","secret-token"));doThrow(new IllegalStateException("https://token/secret-token")).when(transport).send(anyMap());
        for(int n=0;n<8;n++){jdbc.update("update notification_outbox set available_at=now()");worker.deliver();}
        assertThat(jdbc.queryForObject("select status from notification_outbox",String.class)).isEqualTo("DEAD");
        verify(transport,times(8)).send(anyMap());worker.deliver();verifyNoMoreInteractions(transport);
        actor(user("ADMIN"));assertThat(recovery.failures().toString()).doesNotContain("secret-token","payload");
        recovery.retryNotification(jdbc.queryForObject("select id from notification_outbox",Long.class));reset(transport);worker.deliver();assertThat(jdbc.queryForObject("select status from notification_outbox",String.class)).isEqualTo("DELIVERED");
    }
    @Test void authenticatedEncryptionRejectsTamperingAndUsesFreshNonces(){String a=cipher.encrypt("token"),b=cipher.encrypt("token");assertThat(a).isNotEqualTo(b);assertThat(cipher.decrypt(a)).isEqualTo("token");assertThatThrownBy(()->cipher.decrypt(a.substring(0,a.length()-4)+"AAAA")).isInstanceOf(IllegalStateException.class);}
    @Test void inboxRetryDoesNotAdvanceCursorOrDuplicateSideEffects(){
        var update=new TelegramUpdate(17L,null);
        doAnswer(call->{outbox.enqueue(Map.of("text","rolled back"));throw new IllegalStateException("sensitive");}).doAnswer(call->{outbox.enqueue(Map.of("text","committed"));return null;}).when(router).handle(update);
        assertThatThrownBy(()->inbox.accept(update,true)).isInstanceOf(IllegalStateException.class);assertThat(inbox.nextOffset()).isNull();assertThat(jdbc.queryForObject("select count(*) from notification_outbox",Integer.class)).isZero();
        inbox.accept(update,true);inbox.accept(update,true);verify(router,times(2)).handle(update);assertThat(inbox.nextOffset()).isEqualTo(18);assertThat(jdbc.queryForObject("select count(*) from notification_outbox",Integer.class)).isEqualTo(1);
    }
    @Test void poisonUpdateIsQuarantinedAndExplicitReplayIsAtomic(){
        var update=new TelegramUpdate(23L,null);doThrow(new IllegalArgumentException("secret")).when(router).handle(update);
        for(int n=0;n<4;n++)assertThatThrownBy(()->inbox.accept(update,true)).isInstanceOf(IllegalArgumentException.class);
        inbox.accept(update,true);assertThat(inbox.nextOffset()).isEqualTo(24);assertThat(jdbc.queryForObject("select status from telegram_inbox_failures",String.class)).isEqualTo("DEAD");
        actor(user("ADMIN"));reset(router);recovery.replayUpdate(23);verify(router).handle(update);assertThat(jdbc.queryForObject("select count(*) from telegram_inbox_failures",Integer.class)).isZero();inbox.accept(update);verifyNoMoreInteractions(router);
    }
    @Test void failedAuthenticationAuditSurvivesRollback(){
        long id=user("ADMIN");jdbc.update("update users set password_hash='test-hash' where id=?",id);String email=jdbc.queryForObject("select email from users where id=?",String.class,id);
        assertThatThrownBy(()->auth.login(new LoginRequest(email,"wrong-password"))).isInstanceOf(ApiException.class);
        assertThat(jdbc.queryForObject("select count(*) from audit_log where action='LOGIN_FAILED_BAD_PASSWORD'",Integer.class)).isEqualTo(1);
        assertThatThrownBy(()->auth.login(new LoginRequest("unknown@example.test","wrong-password"))).isInstanceOf(ApiException.class);
        assertThat(jdbc.queryForObject("select count(*) from audit_log",Integer.class)).isEqualTo(2);
    }
    @Test void expiredRefreshAndDisabledLoginKeepSecurityAudit(){
        long id=user("ADMIN");jdbc.update("update users set password_hash='test-hash' where id=?",id);
        jdbc.update("insert into refresh_tokens(user_id,token_hash,created_at,expires_at,family_id) values (?,?,now(),now()-interval '1 day',?)",id,auth.hashToken("expired-test-token"),java.util.UUID.randomUUID());
        assertThatThrownBy(()->auth.refresh(new kz.bay.parfume.modules.identity.dto.RefreshTokenRequest("expired-test-token"))).isInstanceOf(ApiException.class);
        jdbc.update("update users set status='DISABLED' where id=?",id);String email=jdbc.queryForObject("select email from users where id=?",String.class,id);
        assertThatThrownBy(()->auth.login(new LoginRequest(email,"wrong-password"))).isInstanceOf(ApiException.class);
        assertThat(jdbc.queryForList("select action from audit_log order by id",String.class)).containsExactly("AUTH_REFRESH_TOKEN_REJECTED","LOGIN_DISABLED_USER");
        verify(notifications).notifyAdmins("Попытка входа отключённого пользователя #"+id);
    }
    long fixture(){
        long uid=user("ADMIN");actor(uid);
        long product=jdbc.queryForObject("insert into perfumes(brand,name,volume_ml,sku,purchase_price,sale_price,stock_quantity,min_stock_quantity,max_sale_volume_ml,status,created_at,updated_at,version,image_data_url) values ('Brand','Name',100,'LOAD',2,10,100,10,100,'ACTIVE',now(),now(),0,repeat('x',1000000)) returning id",Long.class);
        long shift=jdbc.queryForObject("insert into cash_shifts(status,opened_by_user_id,opened_at,opening_cash,daily_shift_number,business_date) values ('OPEN',?,now(),100,1,current_date) returning id",Long.class,uid);
        jdbc.update("insert into sales(shift_id,trader_id,payment_method,total_amount,gross_amount,discount_amount,discount_percent,cash_amount,non_cash_amount,created_at) select ?,?,'MIXED',30,30,0,0,10,20,now() from generate_series(1,1000)",shift,uid);
        jdbc.update("insert into sale_items(sale_id,perfume_id,item_type,quantity,unit_price,purchase_price_at_sale) select id,?,'PERFUME',3,10,2 from sales",product);
        return shift;
    }
    @Test void thousandSalesPageHasBoundedPayloadAndGlobalTotals() throws Exception {
        fixture();clearInvocations(observedJdbc);long started=System.nanoTime();var page=reads.read("sales",1,20,"","",null,null,false,null);
        verify(observedJdbc,times(2)).queryForList(anyString(),any(Object[].class));
        verify(observedJdbc,times(1)).queryForMap(anyString(),any(Object[].class));
        verify(observedJdbc,times(1)).queryForObject(anyString(),eq(Long.class),any(Object[].class));
        System.out.println("Read-model fixture: 1000 sales, page=20, 4 reads, elapsedMs="+(System.nanoTime()-started)/1_000_000);
        assertThat(page.total()).isEqualTo(1000);assertThat(page.items()).hasSize(20);assertThat(page.totals().get("revenue")).isEqualTo(new BigDecimal("30000.00"));
        assertThat(page.items().getFirst().get("items")).asList().hasSize(1);
        var catalog=reads.read("perfumes",0,20,"","ACTIVE",null,null,false,null);
        String json=new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(catalog);assertThat(json.length()).isLessThan(2000);assertThat(json).doesNotContain("imageDataUrl");
        assertThat(reads.image("perfumes",((Number)catalog.items().getFirst().get("id")).longValue())).hasSize(1000000);
        assertThatThrownBy(()->reads.read("sales",0,101,"","",null,null,false,null)).isInstanceOf(ApiException.class);
        assertThat(reads.read("audit",0,20,"","",null,null,false,null).total()).isZero();
        assertThat(reads.read("workers",0,20,"","",null,null,false,null).items()).hasSize(1);
        assertThat(reads.read("registrations",0,20,"","",null,null,false,null).items()).isEmpty();
        assertThat(reads.read("expenses",0,20,"","",null,null,false,null).items()).isEmpty();
    }
    @Test void sqlReportRetainsMixedCashAndCostWithThousandReceipts(){long shift=fixture();var r=reports.getCashShiftReport(shift);assertThat(r.revenue()).isEqualByComparingTo("30000");assertThat(r.cashSales()).isEqualByComparingTo("10000");assertThat(r.costOfGoods()).isEqualByComparingTo("6000");assertThat(r.expectedCash()).isEqualByComparingTo("30100");var date=java.time.LocalDate.now(java.time.ZoneId.of("Asia/Bishkek"));var p=reports.getPeriodReport(date,date);assertThat(p.salesCount()).isEqualTo(1000);assertThat(p.dailyBreakdown()).hasSize(1);assertThat(p.profit()).isEqualByComparingTo("24000");assertThat(p.topPerfumes()).hasSize(1);}
    @Test void traderCannotReadAnotherSellersHistoryOrAdminResources(){fixture();var principal=new kz.bay.parfume.shared.security.AuthenticatedUser(user("TRADER"),"Trader","trader@test.local","hash",kz.bay.parfume.shared.security.Role.TRADER,true,true);org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(principal,"",principal.getAuthorities()));assertThat(reads.read("sales",0,20,"","",null,null,false,null).total()).isZero();assertThatThrownBy(()->reads.read("audit",0,20,"","",null,null,false,null)).isInstanceOf(ApiException.class);}
}
