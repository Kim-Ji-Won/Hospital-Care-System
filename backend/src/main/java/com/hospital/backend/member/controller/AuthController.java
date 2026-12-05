package com.hospital.backend.member.controller;

import com.hospital.backend.global.auth.Auth;
import com.hospital.backend.member.dto.LoginRequest;
import com.hospital.backend.member.dto.LoginUser;
import com.hospital.backend.member.dto.SignupRequest;
import com.hospital.backend.member.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    @PostMapping("/login")
    public LoginUser login(@RequestBody @Valid LoginRequest body, HttpServletRequest request) {
        var user = auth.login(body);
        Auth.login(request, AuthService.toSession(user));
        return user;
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(HttpServletRequest request) {
        Auth.logout(request);
    }

    @GetMapping("/me")
    public LoginUser me(HttpServletRequest request) {
        return auth.me(Auth.current(request));
    }

    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.CREATED)
    public LoginUser signup(@RequestBody @Valid SignupRequest body, HttpServletRequest request) {
        var user = auth.signup(body);
        Auth.login(request, AuthService.toSession(user));
        return user;
    }
}
