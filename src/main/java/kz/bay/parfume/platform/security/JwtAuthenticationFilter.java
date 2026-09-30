package kz.bay.parfume.platform.security;

import kz.bay.parfume.shared.security.AuthenticatedUser;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import kz.bay.parfume.modules.identity.persistence.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@lombok.extern.slf4j.Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final UserRepository userRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith(BEARER_PREFIX) || SecurityContextHolder.getContext().getAuthentication() != null) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = header.substring(BEARER_PREFIX.length());
        try {
            Claims claims = jwtService.parseClaims(token);
            String email = claims.getSubject();
            userRepository.findByEmailIgnoreCase(email)
                    .map(UserPrincipalMapper::from)
                    .filter(AuthenticatedUser::isEnabled)
                    .ifPresent(principal -> {
                        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                                principal,
                                null,
                                principal.getAuthorities()
                        );
                        authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                        SecurityContextHolder.getContext().setAuthentication(authentication);
                    });
        } catch (io.jsonwebtoken.JwtException | IllegalArgumentException ignored) {
            SecurityContextHolder.clearContext();
        } catch (RuntimeException failure) {
            SecurityContextHolder.clearContext();
            String id=java.util.UUID.randomUUID().toString();
            log.error("Authentication dependency failure requestId={} errorType={} stack={}", id, failure.getClass().getName(), java.util.Arrays.toString(failure.getStackTrace()));
            response.setStatus(503); response.setHeader("X-Request-ID",id); response.setContentType("application/json");
            response.getWriter().write("{\"message\":\"Authentication temporarily unavailable\",\"requestId\":\""+id+"\"}");
            return;
        }

        filterChain.doFilter(request, response);
    }
}
