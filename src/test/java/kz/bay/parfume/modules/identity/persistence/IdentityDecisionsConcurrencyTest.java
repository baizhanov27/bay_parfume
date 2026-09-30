package kz.bay.parfume.modules.identity.persistence;
import kz.bay.parfume.support.PostgresIntegrationTest;
import kz.bay.parfume.modules.identity.application.*;
import kz.bay.parfume.modules.identity.dto.*;
import kz.bay.parfume.modules.identity.domain.UserStatus;
import kz.bay.parfume.shared.security.Role;
import kz.bay.parfume.shared.exception.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.boot.test.mock.mockito.MockBean;
import java.util.concurrent.*;
import static org.assertj.core.api.Assertions.*;

@Import({WorkerService.class, AdminInvariantLock.class, RegistrationService.class})
class IdentityDecisionsConcurrencyTest extends PostgresIntegrationTest {
    @Autowired WorkerService workers;
    @Autowired RegistrationService registrations;
    @MockBean AuthService auth;
    @MockBean kz.bay.parfume.shared.notification.NotificationGateway notifications;
    @MockBean kz.bay.parfume.modules.audit.application.AuditLogService audit;

    @Test void concurrentDisableAndDemotionLeaveOneActiveAdmin() throws Exception {
        Long first = user("ADMIN"), second = user("ADMIN");
        assertThat(race(
            () -> { actor(first); workers.updateStatus(second, new UserStatusUpdateRequest(UserStatus.DISABLED,"test")); },
            () -> { actor(second); workers.updateRole(first, new UserRoleUpdateRequest(Role.TRADER)); }
        )).isEqualTo(1);
        assertThat(jdbc.queryForObject("select count(*) from users where role='ADMIN' and status='ACTIVE'",Integer.class)).isEqualTo(1);
    }

    @Test void approveAndRejectCommitExactlyOneConsistentDecision() throws Exception {
        String email = java.util.UUID.randomUUID()+"@test.local";
        Long id = jdbc.queryForObject("insert into registration_requests(full_name,email,requested_role,status,telegram_chat_id,created_at,updated_at) values ('Test',?,'TRADER','PENDING','123',now(),now()) returning id",Long.class,email);
        org.mockito.Mockito.when(auth.hashToken(org.mockito.ArgumentMatchers.anyString())).thenAnswer(c -> c.getArgument(0));
        assertThat(race(
            () -> registrations.approve(id,new RegistrationDecisionRequest("ok")),
            () -> registrations.reject(id,new RegistrationDecisionRequest("no"))
        )).isEqualTo(1);
        String status = jdbc.queryForObject("select status from registration_requests where id=?",String.class,id);
        int expected = status.equals("APPROVED") ? 1 : 0;
        assertThat(jdbc.queryForObject("select count(*) from users where email=?",Integer.class,email)).isEqualTo(expected);
        assertThat(jdbc.queryForObject("select count(*) from password_setup_tokens t join users u on u.id=t.user_id where u.email=?",Integer.class,email)).isEqualTo(expected);
    }

    private int race(Runnable first, Runnable second) throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            java.util.List<Future<Integer>> results = new java.util.ArrayList<>();
            for (Runnable action : java.util.List.of(first,second)) results.add(pool.submit(() -> {
                if (!start.await(5,TimeUnit.SECONDS)) throw new IllegalStateException("barrier timeout");
                try { action.run(); return 1; }
                catch (ApiException e) { assertThat(e.getStatus()).isEqualTo(org.springframework.http.HttpStatus.CONFLICT); return 0; }
                finally { org.springframework.security.core.context.SecurityContextHolder.clearContext(); }
            }));
            start.countDown();
            return results.get(0).get(15,TimeUnit.SECONDS)+results.get(1).get(15,TimeUnit.SECONDS);
        }
    }
}
