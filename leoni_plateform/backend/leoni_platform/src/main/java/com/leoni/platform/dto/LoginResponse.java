package com.leoni.platform.dto;

public class LoginResponse {
    private String token;
    private boolean mustChangePassword;
    private String role;

    public LoginResponse(String token, boolean mustChangePassword, String role) {
        this.token = token;
        this.mustChangePassword = mustChangePassword;
        this.role = role;
    }

    public String getToken() { return token; }
    public boolean isMustChangePassword() { return mustChangePassword; }
    public String getRole() { return role; }
}