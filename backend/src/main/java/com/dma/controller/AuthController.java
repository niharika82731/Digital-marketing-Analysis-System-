
package com.dma.controller;

import com.dma.dto.AuthDtos.*;
import com.dma.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    @PostMapping("/register")
    public AuthResponse register(@Valid @RequestBody RegisterRequest r) {
        return auth.register(r);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest r) {
        return auth.login(r);
    }

    @GetMapping("/me")
    public UserDto me(Authentication a) {
        return auth.toDto(auth.byEmail((String) a.getPrincipal()));
    }

    @PutMapping("/profile")
    public UserDto updateProfile(
            Authentication a,
            @Valid @RequestBody UpdateProfileRequest r) {
        return auth.updateProfile((String) a.getPrincipal(), r);
    }

    @PutMapping("/password")
    public Map<String, String> changePassword(
            Authentication a,
            @Valid @RequestBody ChangePasswordRequest r) {
        auth.changePassword((String) a.getPrincipal(), r);
        return Map.of("message", "Password changed successfully");
    }
}
