package com.roomkh;

import com.roomkh.dto.request.MessageRequestDTO;
import com.roomkh.entity.DirectMessage;
import com.roomkh.entity.LandlordProfile;
import com.roomkh.entity.Room;
import com.roomkh.entity.User;
import com.roomkh.exception.BadRequestException;
import com.roomkh.exception.ForbiddenException;
import com.roomkh.exception.ResourceNotFoundException;
import com.roomkh.repository.DirectMessageRepository;
import com.roomkh.repository.RoomRepository;
import com.roomkh.repository.UserRepository;
import com.roomkh.service.MessageService;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class MessageServiceTest {
    private final DirectMessageRepository messages = mock(DirectMessageRepository.class);
    private final RoomRepository rooms = mock(RoomRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final MessageService service = new MessageService(messages, rooms, users);
    private final User landlord = User.builder().userId(10L).fullName("Owner").build();
    private final User renter = User.builder().userId(20L).fullName("Renter").build();
    private final Room room = Room.builder().roomId(1L).roomTitle("Room")
            .landlord(LandlordProfile.builder().user(landlord).build()).build();

    @Test
    void renterSendsAndReadsOwnThread() {
        when(rooms.findById(1L)).thenReturn(Optional.of(room));
        when(users.findById(20L)).thenReturn(Optional.of(renter));
        when(messages.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        MessageRequestDTO request = new MessageRequestDTO();
        request.setRoomId(1L);
        request.setContent(" Hello ");
        var result = service.sendMessage(20L, request);
        assertThat(result.content()).isEqualTo("Hello");
        assertThat(result.senderId()).isEqualTo(20L);
        service.getRoomMessages(1L, 20L, null);
        verify(messages).findByRoomRoomIdAndRenterUserIdAndLandlordUserIdOrderByCreatedAtAscMessageIdAsc(1L, 20L, 10L);
    }

    @Test
    void renterCannotSelectAnotherRentersThread() {
        when(rooms.findById(1L)).thenReturn(Optional.of(room));
        assertThatThrownBy(() -> service.getRoomMessages(1L, 20L, 30L)).isInstanceOf(ForbiddenException.class);
        MessageRequestDTO request = new MessageRequestDTO();
        request.setRoomId(1L);
        request.setRenterId(30L);
        request.setContent("Hi");
        assertThatThrownBy(() -> service.sendMessage(20L, request)).isInstanceOf(ForbiddenException.class);
        verify(messages, never()).save(any());
    }

    @Test
    void landlordMustSelectExistingConversation() {
        when(rooms.findById(1L)).thenReturn(Optional.of(room));
        assertThatThrownBy(() -> service.getRoomMessages(1L, 10L, null)).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> service.getRoomMessages(1L, 10L, 20L)).isInstanceOf(ResourceNotFoundException.class);
        when(messages.existsByRoomRoomIdAndRenterUserIdAndLandlordUserId(1L, 20L, 10L)).thenReturn(true);
        service.getRoomMessages(1L, 10L, 20L);
        verify(messages).findByRoomRoomIdAndRenterUserIdAndLandlordUserIdOrderByCreatedAtAscMessageIdAsc(1L, 20L, 10L);
    }

    @Test
    void inboxKeepsSeparateRentersForSameRoom() {
        User other = User.builder().userId(30L).fullName("Other").build();
        DirectMessage first = DirectMessage.builder().room(room).landlord(landlord).renter(renter)
                .sender(renter).content("latest").createdAt(OffsetDateTime.now()).build();
        DirectMessage second = DirectMessage.builder().room(room).landlord(landlord).renter(other)
                .sender(other).content("other").createdAt(OffsetDateTime.now()).build();
        when(messages.findInbox(10L)).thenReturn(List.of(first, second, first));
        var result = service.getConversations(10L);
        assertThat(result).hasSize(2);
        assertThat(result.get(0).renterId()).isEqualTo(20L);
        assertThat(result.get(1).renterId()).isEqualTo(30L);
    }
}