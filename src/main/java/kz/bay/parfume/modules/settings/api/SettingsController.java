package kz.bay.parfume.modules.settings.api;

import jakarta.validation.Valid;
import kz.bay.parfume.shared.api.ApiResponse;
import kz.bay.parfume.modules.settings.dto.SalesSettingsResponse;
import kz.bay.parfume.modules.settings.dto.SalesSettingsUpdateRequest;
import kz.bay.parfume.shared.security.SecurityUtils;
import kz.bay.parfume.modules.settings.application.SettingsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api")
public class SettingsController {

    private final SettingsService settingsService;

    @GetMapping("/settings/sales")
    public ApiResponse<SalesSettingsResponse> getSalesSettings() {
        return ApiResponse.ok(settingsService.getSalesSettings());
    }

    @PatchMapping("/admin/settings/sales")
    public ApiResponse<SalesSettingsResponse> updateSalesSettings(@Valid @RequestBody SalesSettingsUpdateRequest request) {
        return ApiResponse.ok("Настройки продаж сохранены", settingsService.updateSalesSettings(SecurityUtils.requireCurrentUser().id(), request));
    }
}
