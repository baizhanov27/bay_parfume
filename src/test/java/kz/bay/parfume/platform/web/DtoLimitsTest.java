package kz.bay.parfume.platform.web;
import org.junit.jupiter.api.Test;
import jakarta.validation.Validation;
import kz.bay.parfume.modules.inventory.dto.PerfumeRequest;
import kz.bay.parfume.modules.expenses.dto.ExpenseRequest;
import kz.bay.parfume.modules.identity.dto.TelegramRegistrationRequest;
import kz.bay.parfume.shared.security.Role;
import java.math.BigDecimal;
import static org.assertj.core.api.Assertions.*;
class DtoLimitsTest {
    @Test void pricesRespectNumericPrecisionAndScale() {
        try(var factory=Validation.buildDefaultValidatorFactory()) {
            var validator=factory.getValidator();
            for(String value:java.util.List.of("999999999999.98","999999999999.99")) assertThat(validator.validate(perfume(value))).isEmpty();
            for(String value:java.util.List.of("1000000000000.00","1.001")) assertThat(validator.validate(perfume(value))).isNotEmpty();
        }
    }
    @Test void stringsRespectActualDatabaseLengths() {
        try(var factory=Validation.buildDefaultValidatorFactory()) {
            var validator=factory.getValidator();
            assertThat(validator.validate(new ExpenseRequest("x".repeat(160),"x".repeat(80),BigDecimal.TEN,"x".repeat(500),ExpenseRequest.FundingSource.EXTERNAL,null))).isEmpty();
            assertThat(validator.validate(new ExpenseRequest("x".repeat(161),"x".repeat(81),BigDecimal.TEN,"x".repeat(501),ExpenseRequest.FundingSource.EXTERNAL,null))).hasSize(3);
            assertThat(validator.validate(new TelegramRegistrationRequest("Name","+123456789","a@test.local",Role.TRADER,"x".repeat(64),"x".repeat(64)))).isEmpty();
            assertThat(validator.validate(new TelegramRegistrationRequest("Name","+123456789","a@test.local",Role.TRADER,"x".repeat(65),"x".repeat(65)))).hasSize(2);
        }
    }
    private PerfumeRequest perfume(String price) { return new PerfumeRequest("Brand","Name",10,"sku",BigDecimal.TEN,new BigDecimal(price),0,0,5000); }
}
