package com.example.application.security;

import com.example.application.jooq.tables.records.UserProfileRecord;
import com.example.application.supabase.SupabaseService;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.json.JSONObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Map;
import java.util.Optional;

import static com.example.application.jooq.tables.UserProfile.USER_PROFILE;
import static org.approvaltests.Approvals.verify;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UserServiceTest {
    @Mock
    private SupabaseService mockSupabaseService;

    @Mock(answer = Answers.RETURNS_DEEP_STUBS)
    private DSLContext mockDslContext;

    private UserService userService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        userService = new UserService(mockSupabaseService, mockDslContext);
    }

    @Test
    void saveUser() throws Exception {
        String username = "john_doe";
        when(mockSupabaseService.post(eq("user_profile"), any())).thenReturn("{\"username\":\"john_doe\"}");

        userService.saveUser(username);

        ArgumentCaptor<String> tableCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> jsonCaptor = ArgumentCaptor.forClass(String.class);
        Mockito.verify(mockSupabaseService).post(tableCaptor.capture(), jsonCaptor.capture());
        verify(jsonCaptor.getValue());
    }

    @Test
    void updateUser() throws Exception {
        String username = "john_doe";
        String name = "John Doe";
        byte[] profileImage = new byte[]{1, 2, 3};

        when(mockSupabaseService.get(eq("user_profile"), any())).thenReturn(
                "[{\"username\":\"john_doe\",\"image_url\":\"old_image.jpg\"}]");

        Mockito.doNothing().when(mockSupabaseService).deleteFile(any(), any());
        when(mockSupabaseService.uploadFile(any(), any(), any(), any())).thenReturn("new_image_url.jpg");

        when(mockSupabaseService.patch(eq("user_profile"), any(), any())).thenReturn(
                "{\"username\":\"john_doe\",\"name\":\"John Doe\"}");

        userService.updateUser(username, name, profileImage);

        ArgumentCaptor<String> tableCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> queryCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> jsonCaptor = ArgumentCaptor.forClass(String.class);
        Mockito.verify(mockSupabaseService).patch(tableCaptor.capture(), queryCaptor.capture(), jsonCaptor.capture());

        verify(jsonCaptor.getValue());
    }

    @Test
    void findUserByUsername() {
        String username = "JohnDoe";
        User expectedUser = new User(username, "user", Optional.of("image_url"));

        when(mockDslContext.select().from(USER_PROFILE).where(USER_PROFILE.USERNAME.eq(username.toLowerCase())).fetchOneInto(User.class))
                .thenReturn(expectedUser);

        User actualUser = userService.findUserByUsername(username);
        verify(actualUser.toString());
    }
}
