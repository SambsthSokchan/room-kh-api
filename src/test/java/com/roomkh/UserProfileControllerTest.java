package com.roomkh;

import com.roomkh.controller.UserController;
import com.roomkh.entity.User;
import com.roomkh.exception.GlobalExceptionHandler;
import com.roomkh.mapper.UserMapper;
import com.roomkh.repository.UserRepository;
import com.roomkh.security.CustomUserDetails;
import com.roomkh.service.UserProfileService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class UserProfileControllerTest {
    private final UserRepository users = mock(UserRepository.class);
    private final UserMapper mapper = new UserMapper();
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new UserController(mapper, new UserProfileService(users, mapper)))
            .setControllerAdvice(new GlobalExceptionHandler())
            .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver()).build();

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void updatesCurrentProfile() throws Exception {
        var principal = new CustomUserDetails(User.builder().userId(1L).fullName("Old")
                .email("user@example.com").build());
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null));
        when(users.findById(1L)).thenReturn(Optional.of(principal.getUser()));
        when(users.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        mvc.perform(put("/api/users/me").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"New Name\",\"phoneNumber\":\"012345678\",\"language\":\"ENGLISH\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fullName").value("New Name"))
                .andExpect(jsonPath("$.data.phoneNumber").value("012345678"))
                .andExpect(jsonPath("$.data.language").value("ENGLISH"));
        verify(users).save(principal.getUser());
    }

    @Test
    void rejectsInvalidProfile() throws Exception {
        mvc.perform(put("/api/users/me").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"  \",\"language\":\"ENGLISH\"}"))
                .andExpect(status().isBadRequest());
        verify(users, never()).save(any());
    }

    @Test
    void rejectsAnotherUsersPhoneNumber() throws Exception {
        var principal = new CustomUserDetails(User.builder().userId(1L).fullName("Old").build());
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null));
        when(users.findById(1L)).thenReturn(Optional.of(principal.getUser()));
        when(users.existsByPhoneNumberAndUserIdNot("012345678", 1L)).thenReturn(true);

        mvc.perform(put("/api/users/me").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"New\",\"phoneNumber\":\"012345678\",\"language\":\"KHMER\"}"))
                .andExpect(status().isConflict());
        verify(users, never()).save(any());
    }
}