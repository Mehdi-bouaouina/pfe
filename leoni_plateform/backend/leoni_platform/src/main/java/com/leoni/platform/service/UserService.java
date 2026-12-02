package com.leoni.platform.service;

import com.leoni.platform.dto.UpdateProfileRequest;
import com.leoni.platform.dto.UserResponseDto;
import com.leoni.platform.entity.User;
import com.leoni.platform.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.*;
import java.util.List;
import java.util.UUID;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final Path uploadDir = Paths.get(System.getProperty("user.dir"), "uploads", "profile-images");

    public UserService(UserRepository userRepository) throws IOException {
        this.userRepository = userRepository;
        Files.createDirectories(uploadDir);
    }

    public List<UserResponseDto> getAllUsers() {
        return userRepository.findAll()
                .stream()
                .map(this::mapToDto)
                .toList();
    }

    public UserResponseDto getCurrentUserProfile(String email) {
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new EntityNotFoundException("User not found with email: " + email));

        return mapToDto(user);
    }

    public UserResponseDto updateCurrentUserProfile(String email, UpdateProfileRequest request) {
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new EntityNotFoundException("User not found with email: " + email));

        String cleanDisplayName = request.getDisplayName() == null ? "" : request.getDisplayName().trim();

        if (cleanDisplayName.isEmpty()) {
            cleanDisplayName = extractNameFromEmail(user.getEmail());
        }

        user.setDisplayName(cleanDisplayName);
        userRepository.save(user);

        return mapToDto(user);
    }

    public UserResponseDto uploadCurrentUserAvatar(String email, MultipartFile file) {
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new EntityNotFoundException("User not found with email: " + email));

        if (file == null || file.isEmpty()) {
            throw new RuntimeException("Please select an image");
        }

        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new RuntimeException("Only image files are allowed");
        }

        String extension = getFileExtension(file.getOriginalFilename());
        String fileName = "user_" + user.getId() + "_" + UUID.randomUUID() + extension;

        try {
            if (user.getProfileImagePath() != null && !user.getProfileImagePath().isBlank()) {
                Path oldFile = uploadDir.resolve(user.getProfileImagePath()).normalize();
                Files.deleteIfExists(oldFile);
            }

            Path targetPath = uploadDir.resolve(fileName).normalize();
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);

            user.setProfileImagePath(fileName);
            userRepository.save(user);

            return mapToDto(user);
        } catch (IOException e) {
            throw new RuntimeException("Failed to upload profile image", e);
        }
    }

    public Resource loadAvatarByUserId(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User not found with id: " + userId));

        if (user.getProfileImagePath() == null || user.getProfileImagePath().isBlank()) {
            throw new RuntimeException("User has no profile image");
        }

        try {
            Path filePath = uploadDir.resolve(user.getProfileImagePath()).normalize();
            Resource resource = new UrlResource(filePath.toUri());

            if (!resource.exists() || !resource.isReadable()) {
                throw new RuntimeException("Image file not found");
            }

            return resource;
        } catch (MalformedURLException e) {
            throw new RuntimeException("Failed to load image", e);
        }
    }

    public void deleteUser(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("User not found with id: " + id));

        if (user.getProfileImagePath() != null && !user.getProfileImagePath().isBlank()) {
            try {
                Files.deleteIfExists(uploadDir.resolve(user.getProfileImagePath()).normalize());
            } catch (IOException ignored) {
            }
        }

        userRepository.delete(user);
    }

    private UserResponseDto mapToDto(User user) {
        String displayName = user.getDisplayName();

        if (displayName == null || displayName.trim().isEmpty()) {
            displayName = extractNameFromEmail(user.getEmail());
        }

        String imageUrl = null;
        if (user.getProfileImagePath() != null && !user.getProfileImagePath().isBlank()) {
            imageUrl = "/api/users/" + user.getId() + "/avatar";
        }

        return new UserResponseDto(
                user.getId(),
                user.getEmail(),
                displayName,
                user.getRole(),
                imageUrl
        );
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

    private String getFileExtension(String fileName) {
        String ext = StringUtils.getFilenameExtension(fileName);
        return (ext == null || ext.isBlank()) ? ".png" : "." + ext.toLowerCase();
    }
}