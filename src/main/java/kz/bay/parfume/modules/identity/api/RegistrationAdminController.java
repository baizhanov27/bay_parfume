package kz.bay.parfume.modules.identity.api;

import jakarta.validation.Valid;
import kz.bay.parfume.shared.api.ApiResponse;
import kz.bay.parfume.modules.identity.dto.RegistrationDecisionRequest;
import kz.bay.parfume.modules.identity.dto.RegistrationRequestResponse;
import kz.bay.parfume.modules.identity.domain.RegistrationStatus;
import kz.bay.parfume.modules.identity.application.RegistrationService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin/registrations")
public class RegistrationAdminController {

    private final RegistrationService registrationService;

    @GetMapping
    public ApiResponse<List<RegistrationRequestResponse>> pending(@RequestParam(required = false) RegistrationStatus status) {
        return ApiResponse.ok(registrationService.getRequests(status));
    }

    @PostMapping("/{id}/approve")
    public ApiResponse<Void> approve(@PathVariable Long id, @Valid @RequestBody RegistrationDecisionRequest request) {
        registrationService.approve(id, request);
        return ApiResponse.ok("Заявка подтверждена", null);
    }

    @PostMapping("/{id}/reject")
    public ApiResponse<Void> reject(@PathVariable Long id, @Valid @RequestBody RegistrationDecisionRequest request) {
        registrationService.reject(id, request);
        return ApiResponse.ok("Заявка отклонена", null);
    }
}
