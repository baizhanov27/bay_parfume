package kz.bay.parfume.telegram;

import kz.bay.parfume.dto.registration.TelegramRegistrationRequest;
import kz.bay.parfume.service.RegistrationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TelegramUpdateRouter {

    private final RegistrationService registrationService;

    public void handleRegistrationCommand(TelegramRegistrationRequest request) {
        registrationService.createFromTelegram(request);
    }
}
