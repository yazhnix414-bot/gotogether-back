package com.gotogether.backend.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.Transformation;
import com.cloudinary.utils.ObjectUtils;
import com.gotogether.backend.entity.User;
import com.gotogether.backend.repository.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import javax.imageio.ImageIO;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Map;

@Service
public class UserPhotoService {

    static final long MAX_PHOTO_BYTES = 5L * 1024 * 1024;

    private final Cloudinary cloudinary;
    private final UserRepository userRepository;

    public UserPhotoService(Cloudinary cloudinary, UserRepository userRepository) {
        this.cloudinary = cloudinary;
        this.userRepository = userRepository;
    }

    @Transactional
    public void deleteProfilePhoto(String email) {
        User user = userRepository.findByEmailIgnoreCase(email)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        try {
            cloudinary.uploader().destroy(
                "gotogether/users/user_" + user.getId(),
                ObjectUtils.asMap("invalidate", true)
            );
        } catch (Exception ignored) {
            // The database is the source of truth; a leftover cloud file is harmless.
        }

        user.setProfilePhotoUrl(null);
        userRepository.save(user);
    }

    @Transactional
    public String uploadProfilePhoto(String email, MultipartFile photo) {

        if (photo == null || photo.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please select a photo");
        }

        if (photo.getSize() > MAX_PHOTO_BYTES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Photo size must not exceed 5 MB");
        }

        String contentType = photo.getContentType();

        if (contentType == null
                || !(contentType.equalsIgnoreCase("image/jpeg")
                || contentType.equalsIgnoreCase("image/png")
                || contentType.equalsIgnoreCase("image/webp"))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only JPG, PNG and WEBP images are allowed");
        }

        User user = userRepository.findByEmailIgnoreCase(email)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        try {
            byte[] bytes = photo.getBytes();

            if (ImageIO.read(new ByteArrayInputStream(bytes)) == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid image file");
            }

            Map uploadResult = cloudinary.uploader().upload(
                bytes,
                ObjectUtils.asMap(
                    "folder", "gotogether/users",
                    "public_id", "user_" + user.getId(),
                    "overwrite", true,
                    "invalidate", true,
                    "resource_type", "image",
                    "transformation", new Transformation().width(600).height(600).crop("limit")
                )
            );

            String photoUrl = uploadResult.get("secure_url").toString();

            user.setProfilePhotoUrl(photoUrl);
            userRepository.save(user);

            return photoUrl;

        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (IOException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unable to read the uploaded image");
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Unable to upload photo");
        }
    }
}
