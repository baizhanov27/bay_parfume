package kz.bay.parfume.platform.security;

import jakarta.validation.Validation;
import kz.bay.parfume.modules.identity.dto.LoginRequest;
import kz.bay.parfume.modules.identity.dto.PasswordSetupRequest;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import static org.assertj.core.api.Assertions.assertThat;

class PasswordSecurityTest {
    @Test
    void bcryptDoesNotAcceptLongPasswordSharingTheFirst72Bytes() {
        var encoder = new StrictBcryptPasswordEncoder();
        String password = "a".repeat(72);
        String hash = encoder.encode(password);
        assertThat(encoder.matches(password, hash)).isTrue();
        assertThat(encoder.matches(password + "A", hash)).isFalse();
        assertThat(encoder.matches(password + "B", hash)).isFalse();
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> encoder.encode(password + "A"))
                .isInstanceOf(kz.bay.parfume.shared.exception.ApiException.class);
        // Existing hashes remain compatible for passwords within the supported limit.
        assertThat(encoder.matches("existing-password", new BCryptPasswordEncoder().encode("existing-password"))).isTrue();
    }

    @Test
    void setupAndLoginValidationUseUtf8BytesIncludingUnicode() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            for (String valid : new String[]{"a".repeat(72), "я".repeat(36), "😀".repeat(18)}) {
                assertThat(validator.validate(new PasswordSetupRequest("token", valid))).isEmpty();
                assertThat(validator.validate(new LoginRequest("a@test.local", valid))).isEmpty();
            }
            for (String invalid : new String[]{"a".repeat(73), "я".repeat(37), "😀".repeat(19)}) {
                assertThat(validator.validate(new PasswordSetupRequest("token", invalid))).isNotEmpty();
                assertThat(validator.validate(new LoginRequest("a@test.local", invalid))).isNotEmpty();
            }
        }
    }
}
