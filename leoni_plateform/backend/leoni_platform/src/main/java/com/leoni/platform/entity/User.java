package com.leoni.platform.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "users")
@Getter
@Setter
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "email is required")
    @Email(message = "invalid email")
    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String password;

    @Column(name = "display_name")
    private String displayName;

    @Column(name = "profile_image_path")
    private String profileImagePath;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role = Role.METALS_USER;

    @Column(nullable = false)
    private boolean mustChangePassword = true;

    public User() {}

    public User(String email, String password, String displayName, String profileImagePath, Role role, boolean mustChangePassword) {
        this.email = email;
        this.password = password;
        this.displayName = displayName;
        this.profileImagePath = profileImagePath;
        this.role = role;
        this.mustChangePassword = mustChangePassword;
    }
}