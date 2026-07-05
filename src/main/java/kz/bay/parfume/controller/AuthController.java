package kz.bay.parfume.controller;

import jakarta.validation.Valid;
import kz.bay.parfume.dto.auth.AuthResponse;
import kz.bay.parfume.dto.auth.LoginRequest;
import kz.bay.parfume.dto.auth.PasswordSetupRequest;
import kz.bay.parfume.dto.auth.PasswordSetupTokenCheckResponse;
import kz.bay.parfume.dto.common.ApiResponse;
import kz.bay.parfume.service.AuthService;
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

    @PostMapping("/login")
    public ApiResponse<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok(authService.login(request));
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
