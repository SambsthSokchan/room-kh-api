package com.roomkh;

import com.roomkh.dto.response.RoomResponseDTO;
import com.roomkh.entity.Room;
import com.roomkh.enums.ModerationStatus;
import com.roomkh.mapper.RoomMapper;
import com.roomkh.repository.RoomRepository;
import com.roomkh.service.impl.AdminServiceImpl;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AdminRoomsServiceTest {
    private final RoomRepository rooms = mock(RoomRepository.class);
    private final RoomMapper mapper = mock(RoomMapper.class);
    private final AdminServiceImpl service = new AdminServiceImpl(
            null, null, rooms, null, null, null, null, null, mapper, null);

    @Test
    void mapsAllRoomsRegardlessOfModerationStatus() {
        Room pending = Room.builder().roomId(1L).moderationStatus(ModerationStatus.PENDING).build();
        Room approved = Room.builder().roomId(2L).moderationStatus(ModerationStatus.APPROVED).build();
        RoomResponseDTO first = RoomResponseDTO.builder().roomId(1L).build();
        RoomResponseDTO second = RoomResponseDTO.builder().roomId(2L).build();
        when(rooms.findAll()).thenReturn(List.of(pending, approved));
        when(mapper.toResponse(pending)).thenReturn(first);
        when(mapper.toResponse(approved)).thenReturn(second);

        assertThat(service.getRooms()).containsExactly(first, second);
    }

    @Test
    void returnsEmptyListWhenNoRoomsExist() {
        when(rooms.findAll()).thenReturn(List.of());

        assertThat(service.getRooms()).isEmpty();
    }
}