package com.roomkh;

import com.roomkh.controller.RoomController;
import com.roomkh.entity.User;
import com.roomkh.enums.UserRole;
import com.roomkh.security.CustomUserDetails;
import com.roomkh.service.RoomService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import org.mockito.ArgumentCaptor;
import com.roomkh.dto.request.RoomRequestDTO;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class RoomUpdateControllerTest {
    private final RoomService service = mock(RoomService.class);
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new RoomController(service))
            .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver()).build();

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void updateAcceptsAppRequest() throws Exception {
        CustomUserDetails principal = new CustomUserDetails(User.builder().userId(42L).role(UserRole.LANDLORD).build());
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
        mvc.perform(put("/api/rooms/1").contentType(MediaType.APPLICATION_JSON).content("""
                {"roomTitle":"Room","description":"Nice","roomType":"SINGLE_ROOM", "monthlyRent":100,
                 "city":"Phnom Penh","roomAddress":"Street"}
                """)).andExpect(status().isOk());
        ArgumentCaptor<RoomRequestDTO> request = ArgumentCaptor.forClass(RoomRequestDTO.class);
        verify(service).updateRoom(eq(1L), eq(42L), request.capture());
        assertEquals("Nice", request.getValue().getRoomDescription());
    }
}