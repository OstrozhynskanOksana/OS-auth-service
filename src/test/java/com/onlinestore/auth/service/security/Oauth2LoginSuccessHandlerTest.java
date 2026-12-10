package com.onlinestore.auth.service.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.onlinestore.auth.data.entity.UserEntity;
import com.onlinestore.auth.service.AuthService;
import com.onlinestore.auth.service.exceptions.EmailAlreadyExistsException;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import tools.jackson.databind.json.JsonMapper;

@ExtendWith(MockitoExtension.class)
class Oauth2LoginSuccessHandlerTest {

    private static final String EMAIL = "user@example.com";

    @Mock
    private AuthService authService;
    @Mock
    private JwtService jwtService;

    @Test
    void onAuthenticationSuccess_whenEmailIsVerified_returnsOkWithToken() throws IOException {
        UserEntity user = new UserEntity();
        user.setEmail(EMAIL);
        when(authService.findOrRegisterOauth2User(EMAIL, "google-id")).thenReturn(user);
        when(jwtService.generateToken(user)).thenReturn("jwt");

        MockHttpServletResponse response = login(true);

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getContentAsString())
                .isEqualTo("{\"email\":\"user@example.com\",\"jwt\":\"jwt\"}");
    }

    @Test
    void onAuthenticationSuccess_whenEmailIsNotVerified_returnsForbidden() throws IOException {
        assertThat(login(false).getStatus()).isEqualTo(403);
        verifyNoInteractions(authService);
    }

    @Test
    void onAuthenticationSuccess_whenEmailIsTaken_returnsConflict() throws IOException {
        when(authService.findOrRegisterOauth2User(EMAIL, "google-id"))
                .thenThrow(new EmailAlreadyExistsException());

        assertThat(login(true).getStatus()).isEqualTo(409);
    }

    private MockHttpServletResponse login(boolean emailVerified) throws IOException {
        DefaultOAuth2User principal = new DefaultOAuth2User(
                List.of(),
                Map.of("sub", "google-id", "email", EMAIL, "email_verified", emailVerified),
                "sub");
        MockHttpServletResponse response = new MockHttpServletResponse();

        new Oauth2LoginSuccessHandler(authService, jwtService, new JsonMapper())
                .onAuthenticationSuccess(
                        new MockHttpServletRequest(),
                        response,
                        new TestingAuthenticationToken(principal, null));

        return response;
    }
}
