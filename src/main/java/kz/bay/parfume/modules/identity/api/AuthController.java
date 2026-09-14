package kz.bay.parfume.modules.identity.api;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import kz.bay.parfume.modules.identity.dto.AuthResponse;
import kz.bay.parfume.modules.identity.dto.CurrentUserResponse;
import kz.bay.parfume.modules.identity.dto.LoginRequest;
import kz.bay.parfume.modules.identity.dto.LogoutRequest;
import kz.bay.parfume.modules.identity.dto.PasswordSetupRequest;
import kz.bay.parfume.modules.identity.dto.PasswordSetupTokenCheckResponse;
import kz.bay.parfume.modules.identity.dto.RefreshTokenRequest;
import kz.bay.parfume.shared.api.ApiResponse;
import kz.bay.parfume.modules.identity.application.AuthService;
import kz.bay.parfume.platform.security.RateLimitService;
import kz.bay.parfume.platform.web.RequestUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final RateLimitService rateLimitService;

    @PostMapping("/login")
    public ApiResponse<AuthResponse> login(@Valid @RequestBody LoginRequest request, HttpServletRequest servletRequest) {
        String clientIp = RequestUtils.clientIp(servletRequest);
        rateLimitService.checkLogin(clientIp, request.email());
        AuthResponse response = authService.login(request);
        rateLimitService.resetLogin(clientIp, request.email());
        return ApiResponse.ok(response);
    }

    @PostMapping("/refresh")
    public ApiResponse<AuthResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return ApiResponse.ok(authService.refresh(request));
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(@Valid @RequestBody LogoutRequest request) {
        authService.logout(request);
        return ApiResponse.ok("Сессия завершена", null);
    }

    @GetMapping("/me")
    public ApiResponse<CurrentUserResponse> me() {
        return ApiResponse.ok(authService.me());
    }

    @GetMapping("/password/setup/verify")
    public ApiResponse<PasswordSetupTokenCheckResponse> verifyPasswordSetupToken(@RequestParam String token) {
        return ApiResponse.ok(authService.checkPasswordSetupToken(token));
    }

    @PostMapping("/password/setup")
    public ApiResponse<Void> setupPassword(@Valid @RequestBody PasswordSetupRequest request) {
        authService.setupPassword(request);
        return ApiResponse.ok("Пароль сохранён", null);
    }
}
