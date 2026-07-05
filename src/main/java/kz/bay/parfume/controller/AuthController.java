package kz.bay.parfume.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import kz.bay.parfume.dto.auth.AuthResponse;
import kz.bay.parfume.dto.auth.CurrentUserResponse;
import kz.bay.parfume.dto.auth.LoginRequest;
import kz.bay.parfume.dto.auth.LogoutRequest;
import kz.bay.parfume.dto.auth.PasswordSetupRequest;
import kz.bay.parfume.dto.auth.PasswordSetupTokenCheckResponse;
import kz.bay.parfume.dto.auth.RefreshTokenRequest;
import kz.bay.parfume.dto.common.ApiResponse;
import kz.bay.parfume.service.AuthService;
import kz.bay.parfume.service.RateLimitService;
import kz.bay.parfume.util.RequestUtils;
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
