package com.ridenow.api.service;

import java.util.Set;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ridenow.api.dto.AuthResponse;
import com.ridenow.api.dto.CustomerResponse;
import com.ridenow.api.dto.LoginRequest;
import com.ridenow.api.dto.RegisterRequest;
import com.ridenow.api.entity.AccountStatus;
import com.ridenow.api.entity.RevokedTokenEntity;
import com.ridenow.api.entity.RoleCode;
import com.ridenow.api.entity.RoleEntity;
import com.ridenow.api.entity.UserEntity;
import com.ridenow.api.exception.ApiException;
import com.ridenow.api.repository.RevokedTokenRepository;
import com.ridenow.api.repository.RoleRepository;
import com.ridenow.api.repository.UserRepository;
import com.ridenow.api.security.JwtTokenService;
import com.ridenow.api.security.RideNowPrincipal;

@Service
public class AuthService {
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RevokedTokenRepository revokedTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService tokenService;

    public AuthService(
        UserRepository userRepository,
        RoleRepository roleRepository,
        RevokedTokenRepository revokedTokenRepository,
        PasswordEncoder passwordEncoder,
        JwtTokenService tokenService
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.revokedTokenRepository = revokedTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase();
        String phoneNumber = request.phoneNumber().trim();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflict("An account already exists for this email.");
        }
        if (userRepository.existsByPhoneNumber(phoneNumber)) {
            throw ApiException.conflict("An account already exists for this phone number.");
        }

        RoleEntity customerRole = roleRepository.findByCode(RoleCode.CUSTOMER.name())
            .orElseThrow(() -> new IllegalStateException("CUSTOMER role is missing from the database."));
        UserEntity user = userRepository.save(new UserEntity(
            request.fullName().trim(),
            email,
            phoneNumber,
            passwordEncoder.encode(request.password()),
            customerRole
        ));
        return createAuthResponse(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        UserEntity user = userRepository.findByEmailIgnoreCase(request.email().trim())
            .orElseThrow(ApiException::unauthorized);
        if (user.getAccountStatus() != AccountStatus.ACTIVE
            || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw ApiException.unauthorized();
        }
        return createAuthResponse(user);
    }

    @Transactional
    public void logout(RideNowPrincipal principal) {
        if (principal.tokenId() != null && !revokedTokenRepository.existsByTokenId(principal.tokenId())) {
            revokedTokenRepository.save(new RevokedTokenEntity(
                principal.tokenId(), principal.userId(), principal.tokenExpiresAt()
            ));
        }
    }

    @Transactional(readOnly = true)
    public CustomerResponse getProfile(Long userId) {
        return userRepository.findById(userId)
            .map(this::toCustomerResponse)
            .orElseThrow(() -> ApiException.notFound("Customer"));
    }

    @Transactional
    public CustomerResponse updateProfile(Long userId, String fullName, String phoneNumber) {
        UserEntity user = userRepository.findById(userId)
            .orElseThrow(() -> ApiException.notFound("Customer"));
        String normalizedPhone = phoneNumber.trim();
        if (!user.getPhoneNumber().equals(normalizedPhone)
            && userRepository.existsByPhoneNumber(normalizedPhone)) {
            throw ApiException.conflict("An account already exists for this phone number.");
        }
        user.setFullName(fullName.trim());
        user.setPhoneNumber(normalizedPhone);
        return toCustomerResponse(user);
    }

    private AuthResponse createAuthResponse(UserEntity user) {
        Set<String> roles = user.getRoles().stream()
            .map(RoleEntity::getCode)
            .collect(java.util.stream.Collectors.toUnmodifiableSet());
        JwtTokenService.IssuedToken token = tokenService.issue(user.getId(), user.getEmail(), roles);
        return new AuthResponse(
            token.value(),
            "Bearer",
            tokenService.getExpirationSeconds(),
            toCustomerResponse(user)
        );
    }

    private CustomerResponse toCustomerResponse(UserEntity user) {
        return new CustomerResponse(
            String.valueOf(user.getId()),
            user.getFullName(),
            user.getEmail(),
            user.getPhoneNumber(),
            user.getAccountStatus().name(),
            user.getCreatedAt(),
            user.getRoles().stream().map(RoleEntity::getCode)
                .collect(java.util.stream.Collectors.toUnmodifiableSet())
        );
    }
}
