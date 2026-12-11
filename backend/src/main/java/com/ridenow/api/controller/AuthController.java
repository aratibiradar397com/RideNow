package com.ridenow.api.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ridenow.api.dto.AuthResponse;
import com.ridenow.api.dto.CustomerResponse;
import com.ridenow.api.dto.LoginRequest;
import com.ridenow.api.dto.RegisterRequest;
import com.ridenow.api.dto.UpdateProfileRequest;
import com.ridenow.api.security.RideNowPrincipal;
import com.ridenow.api.service.AuthService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/auth/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/auth/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@AuthenticationPrincipal RideNowPrincipal principal) {
        authService.logout(principal);
    }

    @GetMapping("/customers/me")
    public CustomerResponse getProfile(@AuthenticationPrincipal RideNowPrincipal principal) {
        return authService.getProfile(principal.userId());
    }

    @PatchMapping("/customers/me")
    public CustomerResponse updateProfile(
        @AuthenticationPrincipal RideNowPrincipal principal,
        @Valid @RequestBody UpdateProfileRequest request
    ) {
        return authService.updateProfile(principal.userId(), request.fullName(), request.phoneNumber());
    }
}
