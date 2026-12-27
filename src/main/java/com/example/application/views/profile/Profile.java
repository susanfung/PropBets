package com.example.application.views.profile;

import com.example.application.security.User;
import com.example.application.security.UserService;
import com.example.application.views.MainLayout;
import com.vaadin.flow.component.avatar.Avatar;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.VaadinSession;
import com.vaadin.flow.server.streams.DownloadHandler;
import com.vaadin.flow.server.streams.DownloadResponse;
import com.vaadin.flow.server.streams.UploadHandler;
import org.springframework.beans.factory.annotation.Autowired;

import java.io.ByteArrayInputStream;

@PageTitle("Profile")
@Route(value = "profile", layout = MainLayout.class)
public class Profile extends VerticalLayout {
    private String username;
    private Paragraph usernameParagraph;
    private String name;
    private TextField nameField;
    private String imageUrl;
    private byte[] image;
    private Avatar profileImage;
    private Button saveButton;
    private Upload upload;
    private String contentType;

    @Autowired
    public Profile(UserService userService) {
        username = (String) VaadinSession.getCurrent().getAttribute("username");
        User user = userService.findUserByUsername(username);
        name = user.name().orElse(null);
        imageUrl = user.imageUrl().orElse(null);

        saveButton = new Button("Save");
        saveButton.setEnabled(false);

        usernameParagraph = new Paragraph();
        usernameParagraph.getElement().setProperty("innerHTML", "<b>Username:</b> " + username);
        usernameParagraph.getStyle().set("margin", "0px");

        nameField = new TextField("Name");

        if (name != null) {
            nameField.setValue(name);
        }

        nameField.setValueChangeMode(ValueChangeMode.EAGER);
        nameField.addValueChangeListener(event -> updateSaveButton());

        profileImage = new Avatar();
        profileImage.setHeight("256px");
        profileImage.setWidth("256px");

        if (imageUrl != null && !imageUrl.trim().isEmpty()) {
            profileImage.setImage(imageUrl);
        }

        upload = new Upload(UploadHandler.inMemory((metadata, data) -> {
            profileImage.setImageHandler(
                    DownloadHandler.fromInputStream(event ->
                                                            new DownloadResponse(
                                                                    new ByteArrayInputStream(data),
                                                                    "profile-image",
                                                                    metadata.contentType(),
                                                                    data.length
                                                            )
                    ).inline()
            );

            image = data;
            contentType = metadata.contentType();

            updateSaveButton();
        }));

        upload.setMaxFiles(1);
        upload.setMaxFileSize(5 * 1024 * 1024);

        upload.setAcceptedFileTypes(
                "image/jpeg",
                "image/png",
                "image/gif",
                "image/webp",
                "image/heic"
        );

        saveButton.addClickListener(e -> {
            try {
                userService.updateUser(username, nameField.getValue(), image, contentType);

                name = nameField.getValue();
                image = null;
                contentType = null;

                updateSaveButton();

                Notification.show("Profile updated successfully");

            } catch (Exception ex) {
                Notification.show("Failed to update profile: " + ex.getMessage());
            }
        });

        add(usernameParagraph, nameField, profileImage, upload, saveButton);
    }

    private void updateSaveButton() {
        boolean nameChanged = !nameField.getValue().equals(
                name != null ? name : ""
        );

        boolean imageChanged = image != null;

        saveButton.setEnabled(nameChanged || imageChanged);
    }
}
