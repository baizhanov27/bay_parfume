package kz.bay.parfume.platform.web;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.*;
import org.springframework.mock.web.*;
import kz.bay.parfume.platform.security.*;
import kz.bay.parfume.modules.identity.persistence.UserRepository;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.*;
@ExtendWith(OutputCaptureExtension.class)
class SafeDiagnosticsTest {
    @Test void unexpectedExceptionLogsLocationAndIdWithoutSecret(CapturedOutput output){var request=new MockHttpServletRequest("GET","/api/test");var response=new GlobalExceptionHandler().handleUnexpected(new IllegalStateException("setup?token=TOP_SECRET"),request);String id=response.getHeaders().getFirst("X-Request-ID");assertThat(id).isNotBlank();assertThat(output.getAll()).contains(id,"SafeDiagnosticsTest").doesNotContain("TOP_SECRET");assertThat(response.getBody().toString()).doesNotContain("TOP_SECRET");}
    @Test void jwtDatabaseFailureIs503AndInvalidTokenRemainsUnauthenticated(CapturedOutput output) throws Exception {var jwt=mock(JwtService.class);var users=mock(UserRepository.class);var claims=mock(io.jsonwebtoken.Claims.class);when(jwt.parseClaims("test")).thenReturn(claims);when(claims.getSubject()).thenReturn("user@example.test");when(users.findByEmailIgnoreCase("user@example.test")).thenThrow(new IllegalStateException("database-password=TOP_SECRET"));var filter=new JwtAuthenticationFilter(jwt,users);var request=new MockHttpServletRequest("GET","/api/auth/me");request.addHeader("Authorization","Bearer test");var response=new MockHttpServletResponse();filter.doFilter(request,response,new MockFilterChain());assertThat(response.getStatus()).isEqualTo(503);assertThat(response.getHeader("X-Request-ID")).isNotBlank();assertThat(output.getAll()).doesNotContain("TOP_SECRET");when(jwt.parseClaims("test")).thenThrow(new io.jsonwebtoken.MalformedJwtException("bad token"));var chain=mock(jakarta.servlet.FilterChain.class);filter.doFilter(request,new MockHttpServletResponse(),chain);verify(chain).doFilter(any(),any());}
}
