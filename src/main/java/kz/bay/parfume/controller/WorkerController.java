package kz.bay.parfume.controller;

import jakarta.validation.Valid;
import kz.bay.parfume.dto.auth.UserRoleUpdateRequest;
import kz.bay.parfume.dto.auth.UserStatusUpdateRequest;
import kz.bay.parfume.dto.auth.WorkerResponse;
import kz.bay.parfume.dto.common.ApiResponse;
import kz.bay.parfume.service.WorkerService;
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

    @GetMapping
    public ApiResponse<List<WorkerResponse>> findAll() {
        return ApiResponse.ok(workerService.findAll());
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
