package kz.bay.parfume.support;
import kz.bay.parfume.integration.telegram.application.*;
import kz.bay.parfume.integration.telegram.dto.TelegramUpdate;
import kz.bay.parfume.modules.identity.application.*;
import kz.bay.parfume.modules.audit.application.AuditLogService;
import org.springframework.context.annotation.Import;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.TestPropertySource;
import org.junit.jupiter.api.*;
import static org.assertj.core.api.Assertions.*;
@Import({TelegramUpdateRouter.class,RegistrationService.class,AuthService.class,AuditLogService.class})
@TestPropertySource(properties="app.frontend-origin=https://example.test")
class TelegramRegistrationFlowTest extends PostgresIntegrationTest {
    @Autowired TelegramUpdateRouter router;@Autowired RegistrationService registration;@Autowired AuthService auth;
    @MockBean TelegramBotService notifications;
    @MockBean org.springframework.security.crypto.password.PasswordEncoder passwords;
    @MockBean kz.bay.parfume.platform.security.JwtService jwt;
    @BeforeEach void clean(){jdbc.execute("truncate users,telegram_registration_sessions,registration_requests,audit_log cascade");}
    TelegramUpdate update(String text){return new TelegramUpdate(1L,new TelegramUpdate.Message(new TelegramUpdate.Chat(123L,"private",null),new TelegramUpdate.From(456L,"Test",null,null),text,null));}
    void session(String step,String name,String email){jdbc.update("insert into telegram_registration_sessions(chat_id,telegram_user_id,step,full_name,phone,email,phone_verified_at,phone_verification_attempts,created_at,updated_at) values ('123','456',?,?,?, ?,now(),0,now(),now())",step,name,"+996700000000",email);}
    String step(){return jdbc.queryForObject("select step from telegram_registration_sessions",String.class);}
    @Test void duplicateEmailRollsBackNoBusinessDataButCommitsRecoveryStep(){long id=user("ADMIN");String email=jdbc.queryForObject("select email from users where id=?",String.class,id);session("ROLE","Test User",email);assertThatCode(()->router.handle(update("Продавец"))).doesNotThrowAnyException();assertThat(step()).isEqualTo("EMAIL");assertThat(jdbc.queryForObject("select count(*) from registration_requests",Integer.class)).isZero();router.handle(update("unique@example.test"));assertThat(step()).isEqualTo("ROLE");router.handle(update("Продавец"));assertThat(jdbc.queryForObject("select count(*) from registration_requests",Integer.class)).isEqualTo(1);assertThat(jdbc.queryForObject("select count(*) from telegram_registration_sessions",Integer.class)).isZero();}
    @Test void nameAndEmailBoundsAreCheckedBeforePersistingNextStep(){session("FULL_NAME",null,null);router.handle(update("n".repeat(121)));assertThat(step()).isEqualTo("FULL_NAME");router.handle(update("n".repeat(120)));assertThat(step()).isEqualTo("PHONE");jdbc.update("update telegram_registration_sessions set step='EMAIL'");router.handle(update("a".repeat(150)+"@example.io"));assertThat(step()).isEqualTo("EMAIL");router.handle(update("a".repeat(149)+"@example.io"));assertThat(step()).isEqualTo("ROLE");}
    @Test void oldInvalidNameRecoversRatherThanLoopsAtRole(){session("ROLE","n".repeat(121),"valid@example.test");router.handle(update("Продавец"));assertThat(step()).isEqualTo("FULL_NAME");}
    @Test void reissueRevokesPreviousSetupTokensAndRefusesDisabled(){long id=user("ADMIN");actor(id);jdbc.update("update users set status='PENDING_PASSWORD',telegram_chat_id='123' where id=?",id);registration.reissuePasswordSetup(id);String first=jdbc.queryForObject("select token_hash from password_setup_tokens where user_id=?",String.class,id);registration.reissuePasswordSetup(id);assertThat(jdbc.queryForObject("select count(*) from password_setup_tokens where user_id=?",Integer.class,id)).isEqualTo(1);assertThat(jdbc.queryForObject("select token_hash from password_setup_tokens where user_id=?",String.class,id)).isNotEqualTo(first);jdbc.update("update users set status='DISABLED' where id=?",id);assertThatThrownBy(()->registration.reissuePasswordSetup(id)).isInstanceOf(kz.bay.parfume.shared.exception.ApiException.class);}
}
