
package com.dma.service;

import com.dma.dto.AuthDtos.*;
import com.dma.entity.User;
import com.dma.exception.ApiException;
import com.dma.repository.UserRepository;
import com.dma.security.JwtUtil;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtUtil jwt;

    public AuthService(UserRepository users, PasswordEncoder encoder, JwtUtil jwt) {
        this.users = users;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    public AuthResponse register(RegisterRequest r) {
        String email = r.email().trim().toLowerCase();

        if (users.existsByEmail(email)) {
            throw new ApiException(
                HttpStatus.CONFLICT,
                "An account with this email already exists"
            );
        }

        User u = new User();
        u.setFullName(r.fullName().trim());
        u.setEmail(email);
        u.setPasswordHash(encoder.encode(r.password()));

        u = users.save(u);

        return new AuthResponse(jwt.generate(email), toDto(u));
    }

    public AuthResponse login(LoginRequest r) {
        String email = r.email().trim().toLowerCase();

        User u = users.findByEmail(email)
            .filter(x -> encoder.matches(r.password(), x.getPasswordHash()))
            .orElseThrow(() -> new ApiException(
                HttpStatus.UNAUTHORIZED,
                "Incorrect email or password"
            ));

        return new AuthResponse(jwt.generate(email), toDto(u));
    }

    public long uid(org.springframework.security.core.Authentication a) {
        return byEmail((String) a.getPrincipal()).getId();
    }

    public User byEmail(String email) {
        return users.findByEmail(email)
            .orElseThrow(() -> new ApiException(
                HttpStatus.UNAUTHORIZED,
                "User not found"
            ));
    }

    @Transactional
    public UserDto updateProfile(String email, UpdateProfileRequest request) {
        User user = byEmail(email);
        user.setFullName(request.fullName().trim());

        User saved = users.save(user);
        return toDto(saved);
    }

    @Transactional
    public void changePassword(String email, ChangePasswordRequest request) {
        User user = byEmail(email);

        if (!encoder.matches(
                request.currentPassword(),
                user.getPasswordHash())) {
            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "Current password is incorrect"
            );
        }

        if (encoder.matches(
                request.newPassword(),
                user.getPasswordHash())) {
            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "New password must be different from your current password"
            );
        }

        user.setPasswordHash(encoder.encode(request.newPassword()));
        users.save(user);
    }

    public UserDto toDto(User u) {
        return new UserDto(
            u.getId(),
            u.getFullName(),
            u.getEmail(),
            u.getCreatedAt()
        );
    }
}
