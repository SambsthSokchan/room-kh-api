package com.roomkh;

import com.roomkh.controller.AdminController;
import com.roomkh.dto.response.UserResponseDTO;
import com.roomkh.service.AdminService;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AdminUsersControllerTest {
    private final AdminService service = mock(AdminService.class);
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new AdminController(service)).build();

    @Test
    void usersEndpointReturnsAnEmptyList() throws Exception {
        mvc.perform(get("/api/admin/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").isEmpty());
    }

    @Test
    void usersEndpointReturnsUserDtos() throws Exception {
        when(service.getUsers()).thenReturn(List.of(UserResponseDTO.builder()
                .userId(42L).fullName("Example User").email("user@example.com").build()));

        mvc.perform(get("/api/admin/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].userId").value(42))
                .andExpect(jsonPath("$.data[0].fullName").value("Example User"))
                .andExpect(jsonPath("$.data[0].email").value("user@example.com"))
                .andExpect(jsonPath("$.data[0].password").doesNotExist());
    }
}