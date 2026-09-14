package kz.bay.parfume.shared.util;

import kz.bay.parfume.shared.exception.ApiException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ImageDataUrlValidatorTest {

    @Test
    void acceptsSupportedBase64Image() {
        assertThat(ImageDataUrlValidator.validateAndNormalize("data:image/png;base64,AQID"))
                .isEqualTo("data:image/png;base64,AQID");
    }

    @Test
    void rejectsSvgToPreventActiveContent() {
        assertThatThrownBy(() -> ImageDataUrlValidator.validateAndNormalize("data:image/svg+xml;base64,PHN2Zz4="))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("JPEG, PNG и WebP");
    }

    @Test
    void rejectsMalformedBase64() {
        assertThatThrownBy(() -> ImageDataUrlValidator.validateAndNormalize("data:image/jpeg;base64,%%%"))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Base64");
    }
}
