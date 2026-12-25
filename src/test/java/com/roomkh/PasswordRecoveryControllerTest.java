package com.roomkh;

import com.roomkh.config.JwtAuthenticationFilter;
import com.roomkh.config.SecurityConfig;
import com.roomkh.controller.AuthController;
import com.roomkh.security.JwtTokenProvider;
import com.roomkh.security.JwtUserDetailsService;
import com.roomkh.service.AuthService;
import com.roomkh.service.PasswordResetService;
import com.roomkh.exception.BadRequestException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.mockito.Mockito.doThrow;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
class PasswordRecoveryControllerTest {
    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private PasswordResetService passwordResetService;

    @MockitoBean
    private JwtTokenProvider jwtTokenProvider;

    @MockitoBean
    private JwtUserDetailsService jwtUserDetailsService;

    @Test
    void forgotPasswordIsPublicAndReturnsAnApiResponse() throws Exception {
        mvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"user@example.com\"}"))
                .andExpect(status().is2xxSuccessful())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").isString());
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"email\":\"\"}", "{\"email\":\"not-an-email\"}"})
    void forgotPasswordRejectsInvalidEmailWithoutAuthentication(String body) throws Exception {
        mvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").isString());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{}",
            "{\"token\":\"\",\"newPassword\":\"password123\",\"confirmPassword\":\"password123\"}",
            "{\"token\":\"12345\",\"newPassword\":\"password123\",\"confirmPassword\":\"password123\"}",
            "{\"token\":\"abcdef\",\"newPassword\":\"password123\",\"confirmPassword\":\"password123\"}",
            "{\"token\":\"123456\",\"newPassword\":\"\",\"confirmPassword\":\"\"}",
            "{\"token\":\"123456\",\"newPassword\":\"password123\",\"confirmPassword\":\"different123\"}"
    })
    void resetPasswordRejectsInvalidInputWithoutAuthentication(String body) throws Exception {
        doThrow(new BadRequestException("Passwords do not match"))
                .when(passwordResetService).resetPassword("123456", "password123", "different123");
        mvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").isString());
    }

    @Test
    void resetPasswordIsPublicAndReturnsAnApiResponse() throws Exception {
        mvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"123456\",\"newPassword\":\"password123\",\"confirmPassword\":\"password123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void unrelatedProtectedEndpointStillRequiresAuthentication() throws Exception {
        mvc.perform(get("/api/users/me"))
                .andExpect(status().isForbidden());
    }
}