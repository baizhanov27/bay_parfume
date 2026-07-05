package kz.bay.parfume.controller;

import jakarta.validation.Valid;
import kz.bay.parfume.config.TelegramProperties;
import kz.bay.parfume.dto.common.ApiResponse;
import kz.bay.parfume.dto.registration.RegistrationRequestResponse;
import kz.bay.parfume.dto.registration.TelegramRegistrationRequest;
import kz.bay.parfume.dto.telegram.TelegramUpdate;
import kz.bay.parfume.exception.ApiException;
import kz.bay.parfume.service.RegistrationService;
import kz.bay.parfume.telegram.TelegramUpdateRouter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/telegram")
public class TelegramController {

    private static final String REGISTRATION_SECRET_HEADER = "X-Telegram-Registration-Secret";
    private static final String WEBHOOK_SECRET_HEADER = "X-Telegram-Bot-Api-Secret-Token";

    private final RegistrationService registrationService;
    private final TelegramProperties telegramProperties;
    private final TelegramUpdateRouter telegramUpdateRouter;

    @PostMapping("/registration")
    public ApiResponse<RegistrationRequestResponse> createRegistration(
            @RequestHeader(value = REGISTRATION_SECRET_HEADER, required = false) String registrationSecret,
            @Valid @RequestBody TelegramRegistrationRequest request
    ) {
        validateRegistrationSecret(registrationSecret);
        return ApiResponse.ok("Заявка отправлена ADMIN на проверку", registrationService.createFromTelegram(request));
    }

    @PostMapping("/webhook")
    public ApiResponse<Void> webhook(
            @RequestHeader(value = WEBHOOK_SECRET_HEADER, required = false) String webhookSecret,
            @RequestBody TelegramUpdate update
    ) {
        validateWebhookSecret(webhookSecret);
        telegramUpdateRouter.handle(update);
        return ApiResponse.ok("Telegram update обработан", null);
    }

    private void validateRegistrationSecret(String registrationSecret) {
        if (!telegramProperties.registrationSecretEnabled()) {
            return;
        }
        if (!telegramProperties.registrationSecret().equals(registrationSecret)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Некорректный Telegram registration secret");
        }
    }

    private void validateWebhookSecret(String webhookSecret) {
        if (!telegramProperties.webhookSecretEnabled()) {
            return;
        }
        if (!telegramProperties.webhookSecret().equals(webhookSecret)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Некорректный Telegram webhook secret");
        }
    }
}
