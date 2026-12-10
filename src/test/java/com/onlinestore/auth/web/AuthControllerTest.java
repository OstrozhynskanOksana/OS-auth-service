package com.onlinestore.auth.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.onlinestore.auth.service.AuthService;
import com.onlinestore.auth.service.exceptions.EmailAlreadyExistsException;
import com.onlinestore.auth.service.exceptions.InvalidCredentialsException;
import com.onlinestore.auth.web.dto.AuthDtoResponse;
import com.onlinestore.auth.web.dto.LoginDtoRequest;
import com.onlinestore.auth.web.dto.RegisterDtoRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    private static final String VALID_BODY =
            "{\"email\":\"user@example.com\",\"password\":\"password123\"}";

    @Mock
    private AuthService authService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new AuthController(authService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void registerReturnsCreated() throws Exception {
        when(authService.register(new RegisterDtoRequest("user@example.com", "password123")))
                .thenReturn(new AuthDtoResponse("user@example.com", "jwt"));

        send("/auth/register", VALID_BODY)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("user@example.com"))
                .andExpect(jsonPath("$.jwt").value("jwt"));
    }

    @Test
    void registerReturnsConflictForExistingEmail() throws Exception {
        when(authService.register(new RegisterDtoRequest("user@example.com", "password123")))
                .thenThrow(new EmailAlreadyExistsException("user@example.com"));

        send("/auth/register", VALID_BODY)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value("409 CONFLICT"));
    }

    @Test
    void registerReturnsBadRequestForInvalidBody() throws Exception {
        send("/auth/register", "{\"email\":\"wrong\",\"password\":\"password123\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("email: must be a valid email"));
    }

    @Test
    void loginReturnsToken() throws Exception {
        when(authService.login(new LoginDtoRequest("user@example.com", "password123")))
                .thenReturn(new AuthDtoResponse("user@example.com", "jwt"));

        send("/auth/login", VALID_BODY)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.jwt").value("jwt"));
    }

    @Test
    void loginReturnsUnauthorizedForBadCredentials() throws Exception {
        when(authService.login(new LoginDtoRequest("user@example.com", "password123")))
                .thenThrow(new InvalidCredentialsException());

        send("/auth/login", VALID_BODY)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password"));
    }

    @Test
    void malformedJsonReturnsBadRequest() throws Exception {
        send("/auth/login", "{bad")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("400 BAD_REQUEST"));
    }

    private ResultActions send(String path, String body) throws Exception {
        return mockMvc.perform(
                post(path).contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
