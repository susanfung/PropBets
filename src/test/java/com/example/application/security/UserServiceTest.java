package com.example.application.security;

import com.example.application.supabase.SupabaseService;
import org.jooq.DSLContext;
import org.jooq.SQLDialect;
import org.jooq.conf.Settings;
import org.jooq.conf.StatementType;
import org.jooq.impl.DSL;
import org.jooq.tools.jdbc.MockConnection;
import org.jooq.tools.jdbc.MockDataProvider;
import org.jooq.tools.jdbc.MockResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static com.example.application.jooq.tables.UserProfile.USER_PROFILE;
import static org.approvaltests.Approvals.verify;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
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
    void saveUser() {
        String username = "john_doe";

        userService.saveUser(username);

        verify(mockDslContext.insertInto(USER_PROFILE)
                             .set(USER_PROFILE.USERNAME, username)
                             .set(USER_PROFILE.ROLE, "user")
                             .execute());
    }

    @Test
    void updateUser() throws Exception {
        String username = "john_doe";
        String name = "John Doe";
        byte[] profileImage = new byte[]{1, 2, 3};
        String contentType = "image/jpeg";

        String oldImageUrl =
                "https://example.supabase.co/storage/v1/object/public/profile-images/old_image.jpg";
        String newImageUrl =
                "https://example.supabase.co/storage/v1/object/public/profile-images/new_image.jpg";

        StringBuilder executedSql = new StringBuilder();

        MockDataProvider provider = context -> {
            executedSql.append(context.sql());

            return new MockResult[]{new MockResult(1, null)};
        };

        DSLContext testDslContext = DSL.using(
                new MockConnection(provider),
                SQLDialect.POSTGRES,
                new Settings().withStatementType(StatementType.STATIC_STATEMENT)
        );


        ReflectionTestUtils.setField(
                userService,
                "dslContext",
                testDslContext
        );

        User currentUser = new User(
                username,
                "user",
                Optional.of(oldImageUrl),
                Optional.of("Old Name")
        );
        UserService spyUserService = Mockito.spy(userService);

        doReturn(currentUser)
                .when(spyUserService)
                .findUserByUsername(username);

        when(mockSupabaseService.uploadFile(
                anyString(),
                anyString(),
                any(byte[].class),
                eq(contentType)
        )).thenReturn(newImageUrl);

        spyUserService.updateUser(
                username,
                name,
                profileImage,
                contentType
        );

        verify(executedSql.toString());

        Mockito.verify(mockSupabaseService).uploadFile(
                anyString(),
                anyString(),
                eq(profileImage),
                eq(contentType)
        );

        Mockito.verify(mockSupabaseService).deleteFile(
                anyString(),
                eq("old_image.jpg")
        );
    }

    @Test
    void findUserByUsername() {
        String username = "JohnDoe";
        User expectedUser = new User(username, "user", Optional.of("image_url"), Optional.of("John Doe"));

        when(mockDslContext.select().from(USER_PROFILE).where(USER_PROFILE.USERNAME.equalIgnoreCase(username.toLowerCase())).fetchOneInto(User.class))
                .thenReturn(expectedUser);

        User actualUser = userService.findUserByUsername(username);
        verify(actualUser.toString());
    }
}
