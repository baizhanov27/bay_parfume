package kz.bay.parfume.integration.telegram.api;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import kz.bay.parfume.integration.telegram.config.TelegramProperties;
import kz.bay.parfume.shared.api.ApiResponse;
import kz.bay.parfume.modules.identity.dto.RegistrationRequestResponse;
import kz.bay.parfume.modules.identity.dto.TelegramRegistrationRequest;
import kz.bay.parfume.integration.telegram.dto.TelegramUpdate;
import kz.bay.parfume.shared.exception.ApiException;
import kz.bay.parfume.platform.security.RateLimitService;
import kz.bay.parfume.modules.identity.application.RegistrationService;
import kz.bay.parfume.integration.telegram.application.TelegramUpdateRouter;
import kz.bay.parfume.platform.web.RequestUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/telegram")
public class TelegramController {

    private static final String REGISTRATION_SECRET_HEADER = "X-Telegram-Registration-Secret";
    private static final String WEBHOOK_SECRET_HEADER = "X-Telegram-Bot-Api-Secret-Token";

    private final RegistrationService registrationService;
    private final TelegramProperties telegramProperties;
    private final TelegramUpdateRouter telegramUpdateRouter;
    private final RateLimitService rateLimitService;

    @PostMapping("/registration")
    public ApiResponse<RegistrationRequestResponse> createRegistration(
            @RequestHeader(value = REGISTRATION_SECRET_HEADER, required = false) String registrationSecret,
            @Valid @RequestBody TelegramRegistrationRequest request,
            HttpServletRequest servletRequest
    ) {
        rateLimitService.checkTelegram(RequestUtils.clientIp(servletRequest), "registration");
        validateRegistrationSecret(registrationSecret);
        return ApiResponse.ok("Заявка отправлена ADMIN на проверку", registrationService.createFromTelegram(request));
    }

    @PostMapping("/webhook")
    public ApiResponse<Void> webhook(
            @RequestHeader(value = WEBHOOK_SECRET_HEADER, required = false) String webhookSecret,
            @RequestBody TelegramUpdate update,
            HttpServletRequest servletRequest
    ) {
        rateLimitService.checkTelegram(RequestUtils.clientIp(servletRequest), "webhook");
        validateWebhookSecret(webhookSecret);
        telegramUpdateRouter.handle(update);
        return ApiResponse.ok("Telegram update обработан", null);
    }

    private void validateRegistrationSecret(String registrationSecret) {
        if (!telegramProperties.registrationSecretEnabled()) {
            return;
        }
        if (!secretsEqual(telegramProperties.registrationSecret(), registrationSecret)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Некорректный Telegram registration secret");
        }
    }

    private void validateWebhookSecret(String webhookSecret) {
        if (!telegramProperties.webhookSecretEnabled()) {
            return;
        }
        if (!secretsEqual(telegramProperties.webhookSecret(), webhookSecret)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Некорректный Telegram webhook secret");
        }
    }

    private boolean secretsEqual(String expected, String actual) {
        if (expected == null || actual == null) {
            return false;
        }
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                actual.getBytes(StandardCharsets.UTF_8)
        );
    }
}
