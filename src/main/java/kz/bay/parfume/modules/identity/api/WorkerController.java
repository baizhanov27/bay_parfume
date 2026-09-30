package kz.bay.parfume.modules.identity.api;

import jakarta.validation.Valid;
import kz.bay.parfume.modules.identity.dto.UserRoleUpdateRequest;
import kz.bay.parfume.modules.identity.dto.UserStatusUpdateRequest;
import kz.bay.parfume.modules.identity.dto.WorkerResponse;
import kz.bay.parfume.shared.api.ApiResponse;
import kz.bay.parfume.modules.identity.application.WorkerService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin/workers")
public class WorkerController {

    private final WorkerService workerService;
    private final kz.bay.parfume.modules.identity.application.RegistrationService registrationService;

    @org.springframework.web.bind.annotation.PostMapping("/{id}/password-setup")
    public ApiResponse<Void> reissuePasswordSetup(@PathVariable Long id) {
        registrationService.reissuePasswordSetup(id);
        return ApiResponse.ok("Новая ссылка поставлена в очередь доставки", null);
    }

    @GetMapping
    public ApiResponse<List<WorkerResponse>> findAll() {
        throw new kz.bay.parfume.shared.exception.ApiException(org.springframework.http.HttpStatus.BAD_REQUEST, "Используйте /api/workspace/workers с page и size");
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<WorkerResponse> updateStatus(@PathVariable Long id, @Valid @RequestBody UserStatusUpdateRequest request) {
        return ApiResponse.ok("Статус сотрудника обновлён", workerService.updateStatus(id, request));
    }

    @PatchMapping("/{id}/role")
    public ApiResponse<WorkerResponse> updateRole(@PathVariable Long id, @Valid @RequestBody UserRoleUpdateRequest request) {
        return ApiResponse.ok("Роль сотрудника обновлена", workerService.updateRole(id, request));
    }
}
