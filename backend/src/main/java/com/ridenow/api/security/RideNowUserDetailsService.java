package com.ridenow.api.security;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import com.ridenow.api.entity.AccountStatus;
import com.ridenow.api.repository.UserRepository;

@Service
public class RideNowUserDetailsService implements UserDetailsService {
    private final UserRepository userRepository;

    public RideNowUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        var user = userRepository.findByEmailIgnoreCase(email)
            .orElseThrow(() -> new UsernameNotFoundException("User not found."));
        return User.withUsername(user.getEmail())
            .password(user.getPasswordHash())
            .authorities(user.getRoles().stream().map(role -> "ROLE_" + role.getCode()).toArray(String[]::new))
            .disabled(user.getAccountStatus() != AccountStatus.ACTIVE)
            .build();
    }
}
