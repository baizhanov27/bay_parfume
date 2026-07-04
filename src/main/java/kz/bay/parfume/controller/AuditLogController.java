package kz.bay.parfume.controller;

import kz.bay.parfume.dto.audit.AuditLogResponse;
import kz.bay.parfume.dto.common.ApiResponse;
import kz.bay.parfume.service.AuditLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/audit-log")
public class AuditLogController {

    private final AuditLogService auditLogService;

    @GetMapping
    public ApiResponse<List<AuditLogResponse>> findAll() {
        return ApiResponse.ok(auditLogService.findAll());
    }
}
