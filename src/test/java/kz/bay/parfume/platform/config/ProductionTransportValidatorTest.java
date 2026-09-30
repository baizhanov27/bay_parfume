package kz.bay.parfume.platform.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.util.ReflectionTestUtils;
import static org.assertj.core.api.Assertions.*;

class ProductionTransportValidatorTest {
    @ParameterizedTest
    @ValueSource(strings = {"http://example.com", "https://user:secret@example.com", "https://example.com/path", "*", ""})
    void productionRejectsUnsafeOrigins(String origin) {
        var validator = validator(true, origin);
        assertThatThrownBy(() -> validator.run(null)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void productionAcceptsHttpsAndDevelopmentAllowsLocalHttp() {
        assertThatCode(() -> validator(true, "https://example.com").run(null)).doesNotThrowAnyException();
        assertThatCode(() -> validator(false, "http://localhost:5174").run(null)).doesNotThrowAnyException();
    }

    private ProductionTransportValidator validator(boolean production, String origin) {
        var validator = new ProductionTransportValidator(new AppSecurityProperties(production));
        ReflectionTestUtils.setField(validator, "frontendOrigin", origin);
        ReflectionTestUtils.setField(validator, "corsOrigins", origin);
        return validator;
    }
}
