package com.example.application.security;

import com.example.application.supabase.SupabaseService;
import org.jooq.DSLContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Optional;

import static com.example.application.jooq.tables.UserProfile.USER_PROFILE;

@Service
public class UserService {
    private static final String PROFILE_IMAGES_BUCKET = "profile-images";
    private final SupabaseService supabaseService;
    private final DSLContext dslContext;

    @Autowired
    public UserService(SupabaseService supabaseService, DSLContext dslContext) {
        this.supabaseService = supabaseService;
        this.dslContext = dslContext;
    }

    public void saveUser(String username) {
        dslContext.insertInto(USER_PROFILE)
                  .set(USER_PROFILE.USERNAME, username)
                  .set(USER_PROFILE.ROLE, "user")
                  .execute();
    }

    public void updateUser(String username, String name,
                       byte[] profileImage, String contentType) {

        if (name == null && profileImage == null) {
            return;
        }

        User currentUser = findUserByUsername(username);

        if (currentUser == null) {
            throw new IllegalStateException("User not found: " + username);
        }

        String oldImageUrl = currentUser.imageUrl().orElse(null);
        String newImageUrl = oldImageUrl;
        String newFileName = null;

        if (profileImage != null) {
            if (contentType == null || contentType.isBlank()) {
                throw new IllegalArgumentException("Image content type is required");
            }

            newFileName = username + "_profile_" + System.currentTimeMillis();

            try {
                newImageUrl = supabaseService.uploadFile(
                        PROFILE_IMAGES_BUCKET,
                        newFileName,
                        profileImage,
                        contentType
                );
            } catch (Exception e) {
                throw new RuntimeException("Failed to upload profile image", e);
            }
        }

        User updatedUser = new User(
                currentUser.username(),
                currentUser.role(),
                Optional.ofNullable(newImageUrl),
                Optional.ofNullable(name != null ? name : currentUser.name().orElse(null))
        );
        try {
            int rowsUpdated = dslContext.update(USER_PROFILE)
                                        .set(USER_PROFILE.NAME, updatedUser.name().orElse(null))
                                        .set(USER_PROFILE.IMAGE_URL, updatedUser.imageUrl().orElse(null))
                                        .where(USER_PROFILE.USERNAME.eq(username))
                                        .execute();

            if (rowsUpdated == 0) {
                throw new IllegalStateException("User not found: " + username);
            }
        } catch (RuntimeException e) {
            if (newFileName != null) {
                try {
                    supabaseService.deleteFile(PROFILE_IMAGES_BUCKET, newFileName);
                } catch (Exception cleanupException) {
                    e.addSuppressed(cleanupException);
                }
            }

            throw e;
        }

        if (profileImage != null && oldImageUrl != null && !oldImageUrl.isBlank()) {
            try {
                String oldFileName = extractFileNameFromUrl(oldImageUrl);

                if (oldFileName != null) {
                    supabaseService.deleteFile(
                            PROFILE_IMAGES_BUCKET,
                            oldFileName
                    );
                }
            } catch (Exception e) {
                System.err.println(
                        "Failed to delete old profile image: " + e.getMessage()
                );
            }
        }
    }

    private String extractFileNameFromUrl(String url) {
        if (url == null || url.isEmpty()) return null;

        String[] parts = url.split("/");

        return parts.length > 0 ? parts[parts.length - 1] : null;
    }

    public User findUserByUsername(String username) {
        return dslContext.select()
                         .from(USER_PROFILE)
                         .where(USER_PROFILE.USERNAME.equalIgnoreCase(username.toLowerCase()))
                         .fetchOneInto(User.class);
    }
}
