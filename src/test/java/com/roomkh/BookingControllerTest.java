package com.roomkh;

import com.roomkh.controller.BookingController;
import com.roomkh.entity.User;
import com.roomkh.enums.UserRole;
import com.roomkh.security.CustomUserDetails;
import com.roomkh.service.BookingService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class BookingControllerTest {
    private final BookingService service = mock(BookingService.class);
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new BookingController(service))
            .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
            .build();

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void rootListUsesRenterScope() throws Exception {
        authenticate(UserRole.RENTER);
        when(service.getMyBookings(42L)).thenReturn(List.of());

        mvc.perform(get("/api/bookings")).andExpect(status().isOk());

        verify(service).getMyBookings(42L);
        verify(service, never()).getLandlordBookings(anyLong());
    }

    @Test
    void rootListUsesLandlordScope() throws Exception {
        authenticate(UserRole.LANDLORD);
        when(service.getLandlordBookings(42L)).thenReturn(List.of());

        mvc.perform(get("/api/bookings")).andExpect(status().isOk());

        verify(service).getLandlordBookings(42L);
        verify(service, never()).getMyBookings(anyLong());
    }

    private void authenticate(UserRole role) {
        CustomUserDetails principal = new CustomUserDetails(User.builder().userId(42L).role(role).build());
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
    }
}