package kz.bay.parfume.controller;

import jakarta.validation.Valid;
import kz.bay.parfume.dto.common.ApiResponse;
import kz.bay.parfume.dto.registration.RegistrationRequestResponse;
import kz.bay.parfume.dto.registration.TelegramRegistrationRequest;
import kz.bay.parfume.service.RegistrationService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/telegram")
public class TelegramController {

    private final RegistrationService registrationService;

    @PostMapping("/registration")
    public ApiResponse<RegistrationRequestResponse> createRegistration(@Valid @RequestBody TelegramRegistrationRequest request) {
        return ApiResponse.ok("Заявка отправлена ADMIN на проверку", registrationService.createFromTelegram(request));
    }
}
