package com.roomkh;

import com.roomkh.controller.AdminController;
import com.roomkh.dto.response.RoomResponseDTO;
import com.roomkh.enums.ModerationStatus;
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

class AdminRoomsControllerTest {
    private final AdminService service = mock(AdminService.class);
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new AdminController(service)).build();

    @Test
    void roomsEndpointReturnsAnEmptyList() throws Exception {
        mvc.perform(get("/api/admin/rooms"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").isEmpty());
    }

    @Test
    void roomsEndpointReturnsRoomDtos() throws Exception {
        when(service.getRooms()).thenReturn(List.of(
                RoomResponseDTO.builder().roomId(1L).roomTitle("First")
                        .moderationStatus(ModerationStatus.PENDING).build(),
                RoomResponseDTO.builder().roomId(2L).roomTitle("Second")
                        .moderationStatus(ModerationStatus.APPROVED).build()));

        mvc.perform(get("/api/admin/rooms"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].roomId").value(1))
                .andExpect(jsonPath("$.data[0].moderationStatus").value("PENDING"))
                .andExpect(jsonPath("$.data[1].roomTitle").value("Second"))
                .andExpect(jsonPath("$.data[1].moderationStatus").value("APPROVED"));
    }
}