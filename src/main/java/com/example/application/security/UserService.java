package com.example.application.security;

import com.example.application.supabase.SupabaseService;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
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
        String jsonBody = String.format("{\"username\":\"%s\",\"role\":\"user\"}", username);
        try {
            supabaseService.post("user_profile", jsonBody);
        } catch (Exception e) {
            throw new RuntimeException("Failed to save user to Supabase", e);
        }
    }

    public void updateUser(String username, String name, byte[] profileImage) {
        updateUser(username, name, profileImage, null);
    }

    public void updateUser(String username, String name, byte[] profileImage, String contentType) {
        try {
            JSONObject update = new JSONObject();

            if (name != null) {
                update.put("name", name);
            }

            if (profileImage != null) {
                User currentUser = findUserByUsername(username);
                if (currentUser != null && currentUser.imageUrl().isPresent()) {
                    String oldImageUrl = currentUser.imageUrl().get();

                    if (oldImageUrl != null && !oldImageUrl.isEmpty()) {
                        try {
                            String fileName = extractFileNameFromUrl(oldImageUrl);

                            if (fileName != null) {
                                supabaseService.deleteFile(PROFILE_IMAGES_BUCKET, fileName);
                            }
                        } catch (Exception e) {
                            System.err.println("Failed to delete old profile image: " + e.getMessage());
                        }
                    }
                }

                String fileName = username + "_profile_" + System.currentTimeMillis() + getFileExtension(contentType);
                String imageUrl = supabaseService.uploadFile(PROFILE_IMAGES_BUCKET, fileName, profileImage, contentType != null ? contentType : "image/jpeg");
                update.put("image_url", imageUrl);
            }

            if (update.length() == 0) {
                return;
            }

            String encodedUsername = URLEncoder.encode(username, StandardCharsets.UTF_8);
            supabaseService.patch("user_profile", "username=eq." + encodedUsername, update.toString());
        } catch (Exception e) {
            throw new RuntimeException("Failed to update user in Supabase", e);
        }
    }

    private String extractFileNameFromUrl(String url) {
        if (url == null || url.isEmpty()) return null;

        String[] parts = url.split("/");

        return parts.length > 0 ? parts[parts.length - 1] : null;
    }

    private String getFileExtension(String contentType) {
        if (contentType == null) return ".jpg";

        switch (contentType.toLowerCase()) {
            case "image/png": return ".png";
            case "image/gif": return ".gif";
            case "image/webp": return ".webp";
            case "image/heic": return ".heic";
            case "image/jpeg":
            case "image/jpg":
            default: return ".jpg";
        }
    }

    public User findUserByUsername(String username) {
        return dslContext.select()
                         .from(USER_PROFILE)
                         .where(USER_PROFILE.USERNAME.equalIgnoreCase(username.toLowerCase()))
                         .fetchOneInto(User.class);
    }
}
