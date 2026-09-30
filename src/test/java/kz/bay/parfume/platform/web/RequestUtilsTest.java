package kz.bay.parfume.platform.web;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import static org.assertj.core.api.Assertions.assertThat;

class RequestUtilsTest {
    @Test
    void spoofedForwardingHeadersDoNotChangeClientAddress() {
        var request = new MockHttpServletRequest();
        request.setRemoteAddr("203.0.113.9");
        request.addHeader("X-Forwarded-For", "attacker, 127.0.0.1");
        request.addHeader("X-Real-IP", "127.0.0.1");
        assertThat(RequestUtils.clientIp(request)).isEqualTo("203.0.113.9");
    }
}
