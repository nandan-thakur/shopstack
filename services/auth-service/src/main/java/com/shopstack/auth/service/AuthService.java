package com.shopstack.auth.service;

import com.shopstack.auth.domain.AuthUser;
import com.shopstack.auth.repo.AuthUserRepository;
import com.shopstack.auth.security.JwtService;
import com.shopstack.common.error.DuplicateResourceException;
import com.shopstack.common.error.UnauthorizedException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final AuthUserRepository users;
    private final JwtService jwt;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public AuthService(AuthUserRepository users, JwtService jwt) {
        this.users = users;
        this.jwt = jwt;
    }

    @Transactional
    public AuthUser register(String email, String name, String rawPassword) {
        if (users.existsByEmail(email)) {
            throw new DuplicateResourceException("email already registered: " + email);
        }
        return users.save(new AuthUser(email, name, encoder.encode(rawPassword)));
    }

    public String login(String email, String rawPassword) {
        AuthUser user = users.findByEmail(email)
                .filter(u -> encoder.matches(rawPassword, u.getPasswordHash()))
                .orElseThrow(() -> new UnauthorizedException("invalid email or password"));
        return jwt.issue(user.getId(), user.getEmail(), user.getName());
    }
}
