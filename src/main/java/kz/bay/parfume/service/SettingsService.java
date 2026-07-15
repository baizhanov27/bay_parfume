package kz.bay.parfume.service;

import kz.bay.parfume.dto.settings.SalesSettingsResponse;
import kz.bay.parfume.dto.settings.SalesSettingsUpdateRequest;
import kz.bay.parfume.entity.settings.AppSetting;
import kz.bay.parfume.exception.ApiException;
import kz.bay.parfume.repository.AppSettingRepository;
import kz.bay.parfume.util.MoneyUtils;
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

    private final AppSettingRepository appSettingRepository;
    private final AuditLogService auditLogService;

    @Transactional(readOnly = true)
    public SalesSettingsResponse getSalesSettings() {
        return new SalesSettingsResponse(getMaxSaleDiscountPercent());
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
        return new SalesSettingsResponse(maxDiscount);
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
