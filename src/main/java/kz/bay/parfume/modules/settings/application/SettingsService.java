package kz.bay.parfume.modules.settings.application;

import kz.bay.parfume.modules.audit.application.AuditLogService;

import kz.bay.parfume.modules.settings.dto.SalesSettingsResponse;
import kz.bay.parfume.modules.settings.dto.SalesSettingsUpdateRequest;
import kz.bay.parfume.modules.settings.domain.AppSetting;
import kz.bay.parfume.shared.exception.ApiException;
import kz.bay.parfume.modules.settings.persistence.AppSettingRepository;
import kz.bay.parfume.shared.util.MoneyUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Service
@RequiredArgsConstructor
public class SettingsService {

    private static final String MAX_SALE_DISCOUNT_PERCENT_KEY = "sales.maxDiscountPercent";
    private static final BigDecimal DEFAULT_MAX_SALE_DISCOUNT_PERCENT = new BigDecimal("20.00");

    @org.springframework.beans.factory.annotation.Value("${app.business-time-zone:Asia/Bishkek}")
    private String businessTimeZone = "Asia/Bishkek";

    private final AppSettingRepository appSettingRepository;
    private final AuditLogService auditLogService;

    @Transactional(readOnly = true)
    public SalesSettingsResponse getSalesSettings() {
        return new SalesSettingsResponse(getMaxSaleDiscountPercent(), businessTimeZone);
    }

    @Transactional(readOnly = true)
    public BigDecimal getMaxSaleDiscountPercent() {
        return appSettingRepository.findBySettingKey(MAX_SALE_DISCOUNT_PERCENT_KEY)
                .map(AppSetting::getSettingValue)
                .map(this::parsePercent)
                .orElse(DEFAULT_MAX_SALE_DISCOUNT_PERCENT);
    }

    @Transactional
    public SalesSettingsResponse updateSalesSettings(Long actorUserId, SalesSettingsUpdateRequest request) {
        BigDecimal maxDiscount = validatePercent(request.maxSaleDiscountPercent());
        AppSetting setting = appSettingRepository.findBySettingKey(MAX_SALE_DISCOUNT_PERCENT_KEY)
                .orElseGet(() -> {
                    AppSetting created = new AppSetting();
                    created.setSettingKey(MAX_SALE_DISCOUNT_PERCENT_KEY);
                    return created;
                });
        setting.setSettingValue(maxDiscount.toPlainString());
        setting.setUpdatedAt(OffsetDateTime.now());
        appSettingRepository.save(setting);
        auditLogService.log(actorUserId, "SETTINGS_UPDATED", "APP_SETTING", setting.getId(), "maxSaleDiscountPercent=" + maxDiscount);
        return new SalesSettingsResponse(maxDiscount, businessTimeZone);
    }

    private BigDecimal parsePercent(String value) {
        try {
            return validatePercent(new BigDecimal(value));
        } catch (NumberFormatException exception) {
            return DEFAULT_MAX_SALE_DISCOUNT_PERCENT;
        }
    }

    private BigDecimal validatePercent(BigDecimal value) {
        BigDecimal normalized = MoneyUtils.tenge(value == null ? BigDecimal.ZERO : value);
        if (normalized.compareTo(BigDecimal.ZERO) < 0 || normalized.compareTo(new BigDecimal("100.00")) > 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Максимальная скидка должна быть от 0% до 100%");
        }
        return normalized;
    }
}
