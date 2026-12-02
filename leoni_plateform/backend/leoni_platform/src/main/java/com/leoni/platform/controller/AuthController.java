package com.leoni.platform.controller;

import com.leoni.platform.dto.AdminCreateUserRequest;
import com.leoni.platform.dto.ChangePasswordRequest;
import com.leoni.platform.dto.LoginRequest;
import com.leoni.platform.dto.LoginResponse;
import com.leoni.platform.entity.Role;
import com.leoni.platform.entity.User;
import com.leoni.platform.repository.UserRepository;
import com.leoni.platform.security.JwtService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "http://localhost:4200")
public class AuthController {

    private final JwtService jwtService;
    private final UserRepository users;
    private final PasswordEncoder encoder;

    public AuthController(JwtService jwtService,
                          UserRepository users,
                          PasswordEncoder encoder) {
        this.jwtService = jwtService;
        this.users = users;
        this.encoder = encoder;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest req) {

        String email = req.getEmail() == null ? "" : req.getEmail().trim().toLowerCase();
        String password = req.getPassword() == null ? "" : req.getPassword();

        User u = users.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"
                ));

        boolean passwordMatches = encoder.matches(password, u.getPassword());
        if (!passwordMatches) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid password"
            );
        }

        String token = jwtService.generateToken(u.getEmail(), u.getRole().name());

        return new LoginResponse(token, u.isMustChangePassword(), u.getRole().name());
    }

    @PostMapping("/change-password")
    public String changePassword(@Valid @RequestBody ChangePasswordRequest req,
                                 Authentication authentication) {

        String email = authentication.getName();

        User u = users.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"
                ));

        u.setPassword(encoder.encode(req.getNewPassword()));
        u.setMustChangePassword(false);
        users.save(u);

        return "Password updated successfully";
    }

    @PostMapping("/admin/create-user")
    public String adminCreateUser(@Valid @RequestBody AdminCreateUserRequest req) {

        String email = req.getEmail() == null ? "" : req.getEmail().trim().toLowerCase();

        if (users.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "User already exists: " + email
            );
        }

        Role role;
        try {
            role = Role.valueOf(req.getRole().trim().toUpperCase());
        } catch (Exception e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid role. Allowed roles: ADMIN, METALS_USER, SUSTAINABILITY_USER, MULTISOURCING_USER"
            );
        }

        User u = new User();
        u.setEmail(email);
        u.setPassword(encoder.encode(req.getTempPassword()));
        u.setDisplayName(extractNameFromEmail(email));
        u.setRole(role);
        u.setMustChangePassword(true);

        users.save(u);

        return "User created successfully";
    }

    private String extractNameFromEmail(String email) {
        if (email == null || !email.contains("@")) {
            return "user";
        }

        String firstPart = email.split("@")[0];
        if (firstPart.contains(".")) {
            return firstPart.split("\\.")[0];
        }

        return firstPart;
    }
}