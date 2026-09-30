package kz.bay.parfume.modules.audit.api;

import kz.bay.parfume.modules.audit.dto.AuditLogResponse;
import kz.bay.parfume.shared.api.ApiResponse;
import kz.bay.parfume.modules.audit.application.AuditLogService;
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
        throw new kz.bay.parfume.shared.exception.ApiException(org.springframework.http.HttpStatus.BAD_REQUEST, "Используйте /api/workspace/audit с page и size");
    }
}
