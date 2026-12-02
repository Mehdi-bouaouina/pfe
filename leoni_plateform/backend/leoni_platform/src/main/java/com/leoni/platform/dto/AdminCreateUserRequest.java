package com.leoni.platform.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class AdminCreateUserRequest {

    @NotBlank(message = "Email is required")
    @Pattern(
            regexp = "^[A-Za-z0-9._%+-]+@leoni\\.com$",
            message = "Only @leoni.com emails are allowed"
    )
    private String email;

    @NotBlank(message = "Temporary password is required")
    private String tempPassword;

    @NotBlank(message = "Role is required")
    @Pattern(
            regexp = "ADMIN|METALS_USER|SUSTAINABILITY_USER|MULTISOURCING_USER",
            message = "Invalid role"
    )
    private String role = "METALS_USER";

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getTempPassword() { return tempPassword; }
    public void setTempPassword(String tempPassword) { this.tempPassword = tempPassword; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
}