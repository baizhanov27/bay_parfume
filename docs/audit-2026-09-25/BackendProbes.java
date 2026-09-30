// Audit evidence only. Uses mocks, no database or external services.
// Run with run-backend-probes.ps1 after mvnw.cmd test.
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.*;
import java.util.concurrent.*;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.http.MediaType;
import kz.bay.parfume.modules.identity.application.AuthService;
import kz.bay.parfume.modules.identity.api.AuthController;
import kz.bay.parfume.modules.identity.domain.*;
import kz.bay.parfume.modules.identity.dto.*;
import kz.bay.parfume.modules.identity.persistence.*;
import kz.bay.parfume.modules.audit.application.AuditLogService;
import kz.bay.parfume.modules.sales.api.SaleController;
import kz.bay.parfume.modules.sales.application.SaleService;
import kz.bay.parfume.modules.sales.dto.*;
import kz.bay.parfume.modules.sales.domain.PaymentMethod;
import kz.bay.parfume.modules.reports.api.ReportController;
import kz.bay.parfume.modules.reports.application.ReportService;
import kz.bay.parfume.platform.security.*;
import kz.bay.parfume.platform.config.*;
import kz.bay.parfume.platform.web.*;
import kz.bay.parfume.shared.notification.NotificationGateway;
import kz.bay.parfume.shared.security.Role;
import jakarta.validation.Validation;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

public class BackendProbes {
    static int checks;
    static void observed(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
        checks++;
        System.out.println("OBSERVED: " + message);
    }
    static AuthService auth(UserRepository users, PasswordSetupTokenRepository setup, RefreshTokenRepository refresh) {
        var jwt = mock(JwtService.class);
        when(jwt.getTtlSeconds()).thenReturn(3600L);
        var encoder = mock(PasswordEncoder.class);
        when(encoder.encode(any())).thenReturn("test-hash");
        var service = new AuthService(users, setup, refresh, encoder, jwt,
                mock(NotificationGateway.class), mock(AuditLogService.class));
        ReflectionTestUtils.setField(service, "refreshTtlDays", 30L);
        return service;
    }
    public static void main(String[] args) throws Exception {
        var users = mock(UserRepository.class);
        var setup = mock(PasswordSetupTokenRepository.class);
        var refresh = mock(RefreshTokenRepository.class);
        var service = auth(users, setup, refresh);
        var disabled = new User(); disabled.setId(1L); disabled.setStatus(UserStatus.DISABLED);
        var token = new PasswordSetupToken(); token.setUserId(1L); token.setExpiresAt(OffsetDateTime.now().plusHours(1));
        when(setup.findByTokenHashAndUsedAtIsNull(any())).thenReturn(Optional.of(token));
        when(users.findById(1L)).thenReturn(Optional.of(disabled));
        service.setupPassword(new PasswordSetupRequest("unused-token", "new-password"));
        observed(disabled.getStatus() == UserStatus.ACTIVE, "password setup reactivates DISABLED user");

        var active = new User(); active.setId(2L); active.setStatus(UserStatus.ACTIVE);
        active.setRole(Role.TRADER); active.setPasswordHash("hash"); active.setEmail("audit@example.test");
        when(users.findById(2L)).thenReturn(Optional.of(active));
        var barrier = new CyclicBarrier(2);
        when(refresh.findByTokenHash(any())).thenAnswer(invocation -> {
            var snapshot = new RefreshToken(); snapshot.setId(50L); snapshot.setUserId(2L);
            snapshot.setExpiresAt(OffsetDateTime.now().plusDays(1));
            barrier.await(5, TimeUnit.SECONDS);
            return Optional.of(snapshot);
        });
        try (var pool = Executors.newFixedThreadPool(2)) {
            var a = pool.submit(() -> service.refresh(new RefreshTokenRequest("same-token")));
            var b = pool.submit(() -> service.refresh(new RefreshTokenRequest("same-token")));
            observed(!a.get(8, TimeUnit.SECONDS).refreshToken().equals(b.get(8, TimeUnit.SECONDS).refreshToken()),
                    "two unlocked token snapshots produce two refresh successors (mock interleaving, not PostgreSQL)");
        }

        var mvc = MockMvcBuilders.standaloneSetup(
                new AuthController(mock(AuthService.class), mock(RateLimitService.class)),
                new SaleController(mock(SaleService.class)),
                new ReportController(mock(ReportService.class)))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
        observed(mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{")).andReturn().getResponse().getStatus() == 500,
                "malformed JSON maps to HTTP 500");
        observed(mvc.perform(post("/api/sales").contentType(MediaType.APPLICATION_JSON).content("{}")).andReturn().getResponse().getStatus() == 500,
                "missing Idempotency-Key maps to HTTP 500");
        observed(mvc.perform(get("/api/reports/daily")).andReturn().getResponse().getStatus() == 500,
                "missing report date maps to HTTP 500");
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var request = new SaleRequest(1L, PaymentMethod.CASH, BigDecimal.ZERO, null, Arrays.asList((SaleItemRequest)null));
            observed(factory.getValidator().validate(request).isEmpty(), "items:[null] passes Bean Validation");
        }

        var req = new MockHttpServletRequest(); req.setRemoteAddr("172.18.0.5");
        req.addHeader("X-Forwarded-For", "spoofed-client, 203.0.113.5");
        observed(RequestUtils.clientIp(req).equals("spoofed-client"), "client controls rate-limit IP through first X-Forwarded-For value");

        var limiter = new RateLimitService();
        ReflectionTestUtils.setField(limiter, "loginMaxAttempts", 1);
        ReflectionTestUtils.setField(limiter, "loginWindowMinutes", 15L);
        ReflectionTestUtils.setField(limiter, "telegramMaxAttempts", 60);
        ReflectionTestUtils.setField(limiter, "telegramWindowMinutes", 1L);
        var attempts = (Map)ReflectionTestUtils.getField(limiter, "attempts");
        var recordType = Class.forName("kz.bay.parfume.platform.security.RateLimitService$AttemptWindow");
        var ctor = recordType.getDeclaredConstructor(OffsetDateTime.class, int.class); ctor.setAccessible(true);
        attempts.put("login:ip:a@example.test", ctor.newInstance(OffsetDateTime.now().minusMinutes(3), 10));
        limiter.checkTelegram("other", "webhook");
        limiter.checkLogin("ip", "a@example.test");
        observed(attempts.containsKey("login:ip:a@example.test"), "Telegram cleanup removes live 15-minute login window; login is allowed again");

        var validator = new AppSecurityStartupValidator(new AppSecurityProperties(true));
        ReflectionTestUtils.setField(validator, "jwtSecret", "replace_with_long_random_secret_at_least_64_characters");
        ReflectionTestUtils.setField(validator, "accessTtlMinutes", 60L);
        ReflectionTestUtils.setField(validator, "refreshTtlDays", 30L);
        ReflectionTestUtils.setField(validator, "initialAdminEmail", "admin@example.com");
        ReflectionTestUtils.setField(validator, "initialAdminPassword", "change_me_strong_admin_password");
        validator.run(null);
        observed(true, "production validator accepts public .env.server.example JWT and admin password placeholders");

        var bcrypt = new BCryptPasswordEncoder();
        String prefix = "a".repeat(72);
        String hash = bcrypt.encode(prefix + "first-suffix");
        observed(bcrypt.matches(prefix + "different-suffix", hash), "BCrypt 6.4.2 accepts different password suffix after 72 ASCII characters");
        System.out.println("Audit probes reproduced: " + checks);
    }
}
