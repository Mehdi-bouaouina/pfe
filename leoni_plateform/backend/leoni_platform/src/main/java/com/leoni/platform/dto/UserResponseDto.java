package com.leoni.platform.dto;

import com.leoni.platform.entity.Role;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
public class UserResponseDto {
    private Long id;
    private String email;
    private String displayName;
    private Role role;
    private String profileImageUrl;
}