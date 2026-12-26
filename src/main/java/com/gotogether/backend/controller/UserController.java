package com.gotogether.backend.controller;

import com.gotogether.backend.dto.UserProfileResponse;
import com.gotogether.backend.dto.UpdateProfileRequest;
import com.gotogether.backend.entity.User;
import com.gotogether.backend.repository.UserRepository;
import com.gotogether.backend.service.JwtService;
import com.gotogether.backend.service.UserPhotoService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final UserPhotoService userPhotoService;

    public UserController(
            UserRepository userRepository,
            JwtService jwtService,
            UserPhotoService userPhotoService) {
        this.userRepository = userRepository;
        this.jwtService = jwtService;
        this.userPhotoService = userPhotoService;
    }

    @GetMapping("/me")
    public UserProfileResponse getMyProfile(
            Authentication authentication) {

        User user = getLoggedInUser(authentication);

        return convertToResponse(user, null);
    }

    @PutMapping("/me")
    public UserProfileResponse updateMyProfile(
            Authentication authentication,
            @RequestBody UpdateProfileRequest request) {

        User user = getLoggedInUser(authentication);

        if (request.fullName() == null ||
            request.fullName().isBlank()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Name is required"
            );
        }

        if (request.mobileNumber() == null ||
            !request.mobileNumber().replaceAll("[\\s-]", "").matches("^\\+?[0-9]{10,15}$")) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Invalid mobile number"
            );
        }

        if (request.email() == null ||
            !request.email().matches(
                "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Invalid email"
            );
        }

        String newEmail = request.email().trim().toLowerCase();
        String newMobile = request.mobileNumber().trim().replaceAll("[\\s-]", "");
        boolean emailChanged = !newEmail.equalsIgnoreCase(user.getEmail());

        userRepository.findByEmailIgnoreCase(newEmail)
            .filter(existing -> !existing.getId().equals(user.getId()))
            .ifPresent(existing -> {
                throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Email already exists"
                );
            });

        userRepository.findByMobileNumber(newMobile)
            .filter(existing -> !existing.getId().equals(user.getId()))
            .ifPresent(existing -> {
                throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Mobile number already exists"
                );
            });

        user.setFullName(request.fullName().trim());
        user.setMobileNumber(newMobile);
        user.setEmail(newEmail);

        User updatedUser = userRepository.save(user);

        // The JWT subject is the email, so issue a fresh token when it changes.
        String newToken = emailChanged
            ? jwtService.generateToken(updatedUser.getEmail(), updatedUser.getRole())
            : null;

        return convertToResponse(updatedUser, newToken);
    }

    @PostMapping(
        value = "/me/photo",
        consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<?> uploadMyPhoto(
            Authentication authentication,
            @RequestParam("photo") MultipartFile photo) {

        String photoUrl = userPhotoService.uploadProfilePhoto(
            authentication.getName(),
            photo
        );

        return ResponseEntity.ok(Map.of(
            "message", "Profile photo uploaded successfully",
            "photoUrl", photoUrl
        ));
    }

    private User getLoggedInUser(Authentication authentication) {

        return userRepository.findByEmailIgnoreCase(
            authentication.getName()
        ).orElseThrow(() -> new ResponseStatusException(
            HttpStatus.NOT_FOUND, "User not found"
        ));
    }

    @DeleteMapping("/me/photo")
    public ResponseEntity<?> deleteMyPhoto(Authentication authentication) {
        userPhotoService.deleteProfilePhoto(authentication.getName());
        return ResponseEntity.ok(Map.of("message", "Profile photo removed"));
    }

    private UserProfileResponse convertToResponse(User user, String token) {

        return new UserProfileResponse(
            user.getId(),
            user.getFullName(),
            user.getMobileNumber(),
            user.getEmail(),
            user.getRole(),
            user.getCreatedAt(),
            user.getProfilePhotoUrl(),
            token
        );
    }
}