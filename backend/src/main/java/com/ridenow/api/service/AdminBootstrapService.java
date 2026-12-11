package com.ridenow.api.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ridenow.api.entity.RoleCode;
import com.ridenow.api.entity.UserEntity;
import com.ridenow.api.repository.RoleRepository;
import com.ridenow.api.repository.UserRepository;

@Service
public class AdminBootstrapService {
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminBootstrapService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public void createInitialAdmin(String fullName, String email, String phoneNumber, String password) {
        boolean anyValue = isSet(fullName) || isSet(email) || isSet(phoneNumber) || isSet(password);
        if (!anyValue)
            return;
        if (!isSet(fullName) || !isSet(email) || !isSet(phoneNumber) || !isSet(password) || password.length() < 12) {
            throw new IllegalStateException(
                    "Configure all BOOTSTRAP_ADMIN_* values; the initial admin password must contain at least 12 characters.");
        }

        String normalizedEmail = email.trim().toLowerCase();
        String normalizedPhone = phoneNumber.trim();

        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new IllegalStateException(
                    "This email already belongs to an existing account. Use a new email.");
        }

        if (userRepository.existsByPhoneNumber(normalizedPhone)) {
            throw new IllegalStateException(
                    "This phone number already belongs to an existing account. Use a different number.");
        }
        var adminRole = roleRepository.findByCode(RoleCode.ADMIN.name())
                .orElseThrow(() -> new IllegalStateException("ADMIN role is missing from the database."));
        userRepository.save(new UserEntity(
                fullName.trim(),
                normalizedEmail,
                normalizedPhone,
                passwordEncoder.encode(password),
                adminRole));
    }

    private boolean isSet(String value) {
        return value != null && !value.isBlank();
    }
}
