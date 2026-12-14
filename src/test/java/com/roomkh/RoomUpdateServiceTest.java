package com.roomkh;

import com.roomkh.dto.request.RoomRequestDTO;
import com.roomkh.entity.*;
import com.roomkh.enums.*;
import com.roomkh.exception.ForbiddenException;
import com.roomkh.exception.ResourceNotFoundException;
import com.roomkh.mapper.RoomMapper;
import com.roomkh.repository.LandlordProfileRepository;
import com.roomkh.repository.RoomRepository;
import com.roomkh.service.impl.RoomServiceImpl;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RoomUpdateServiceTest {
    private final RoomRepository repository = mock(RoomRepository.class);
    private final RoomServiceImpl service = new RoomServiceImpl(repository, mock(LandlordProfileRepository.class), new RoomMapper());
    private final Room room = Room.builder().landlord(LandlordProfile.builder()
            .user(User.builder().userId(42L).build()).build())
            .moderationStatus(ModerationStatus.APPROVED).build();

    private RoomRequestDTO request() {
        RoomRequestDTO dto = new RoomRequestDTO();
        dto.setRoomTitle(" New title ");
        dto.setRoomType(RoomType.SINGLE_ROOM);
        dto.setMonthlyRent(BigDecimal.TEN);
        dto.setRoomAddress(" Address ");
        dto.setCity(" City ");
        dto.setRoomDescription("Description");
        return dto;
    }

    @Test
    void ownerUpdatesAndPreservesOmittedCollections() {
        room.getPhotos().add(RoomPhoto.builder().room(room).photoUrl("old").build());
        room.getFacilities().add(RoomFacility.builder().room(room).facilityName("Wi-Fi").build());
        when(repository.findById(1L)).thenReturn(Optional.of(room));
        when(repository.save(room)).thenReturn(room);
        service.updateRoom(1L, 42L, request());
        assertEquals("New title", room.getRoomTitle());
        assertEquals("Description", room.getRoomDescription());
        assertEquals(ModerationStatus.PENDING, room.getModerationStatus());
        assertEquals("old", room.getPhotos().getFirst().getPhotoUrl());
        assertEquals("Wi-Fi", room.getFacilities().getFirst().getFacilityName());
    }

    @Test
    void suppliedCollectionsReplaceExistingValues() {
        when(repository.findById(1L)).thenReturn(Optional.of(room));
        when(repository.save(room)).thenReturn(room);
        RoomRequestDTO dto = request();
        dto.setPhotoUrls(List.of(" first ", "second"));
        dto.setFacilities(List.of(" AC ", "AC"));
        service.updateRoom(1L, 42L, dto);
        assertEquals(List.of("first", "second"), room.getPhotos().stream().map(RoomPhoto::getPhotoUrl).toList());
        assertEquals("COVER", room.getPhotos().getFirst().getPhotoType());
        assertEquals("GALLERY", room.getPhotos().get(1).getPhotoType());
        assertEquals(1, room.getFacilities().size());
    }

    @Test
    void rejectsOtherOwnersAndMissingRooms() {
        when(repository.findById(1L)).thenReturn(Optional.of(room));
        assertThrows(ForbiddenException.class, () -> service.updateRoom(1L, 99L, request()));
        assertThrows(ResourceNotFoundException.class, () -> service.updateRoom(2L, 42L, request()));
        verify(repository, never()).save(any());
    }
}