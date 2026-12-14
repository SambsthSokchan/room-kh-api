package com.roomkh.service;

import com.roomkh.dto.request.MessageRequestDTO;
import com.roomkh.dto.response.ConversationResponseDTO;
import com.roomkh.dto.response.MessageResponseDTO;
import com.roomkh.entity.DirectMessage;
import com.roomkh.entity.Room;
import com.roomkh.entity.User;
import com.roomkh.exception.BadRequestException;
import com.roomkh.exception.ForbiddenException;
import com.roomkh.exception.ResourceNotFoundException;
import com.roomkh.repository.DirectMessageRepository;
import com.roomkh.repository.RoomRepository;
import com.roomkh.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class MessageService {
    private final DirectMessageRepository messages;
    private final RoomRepository rooms;
    private final UserRepository users;

    @Transactional(readOnly = true)
    public List<MessageResponseDTO> getRoomMessages(Long roomId, Long userId, Long renterId) {
        Room room = findRoom(roomId);
        Long landlordId = room.getLandlord().getUser().getUserId();
        Long participantId = resolveRenter(roomId, userId, renterId, landlordId);
        return messages.findByRoomRoomIdAndRenterUserIdAndLandlordUserIdOrderByCreatedAtAscMessageIdAsc(
                roomId, participantId, landlordId).stream().map(this::response).toList();
    }

    @Transactional
    public MessageResponseDTO sendMessage(Long userId, MessageRequestDTO request) {
        Room room = findRoom(request.getRoomId());
        User landlord = room.getLandlord().getUser();
        Long renterId = resolveRenter(request.getRoomId(), userId, request.getRenterId(), landlord.getUserId());
        User renter = users.findById(renterId).orElseThrow(() -> new ResourceNotFoundException("User not found"));
        User sender = userId.equals(landlord.getUserId()) ? landlord : renter;
        DirectMessage message = DirectMessage.builder().room(room).renter(renter).landlord(landlord)
                .sender(sender).content(request.getContent().trim()).createdAt(OffsetDateTime.now()).build();
        return response(messages.save(message));
    }

    @Transactional(readOnly = true)
    public List<ConversationResponseDTO> getConversations(Long userId) {
        Map<List<Long>, ConversationResponseDTO> conversations = new LinkedHashMap<>();
        for (DirectMessage message : messages.findInbox(userId)) {
            Long roomId = message.getRoom().getRoomId();
            Long renterId = message.getRenter().getUserId();
            Long landlordId = message.getLandlord().getUserId();
            User peer = userId.equals(renterId) ? message.getLandlord() : message.getRenter();
            conversations.putIfAbsent(List.of(roomId, renterId, landlordId), new ConversationResponseDTO(
                    roomId, renterId, message.getRoom().getRoomTitle(), peer.getFullName(),
                    message.getContent(), message.getCreatedAt()));
        }
        return List.copyOf(conversations.values());
    }

    private Room findRoom(Long roomId) {
        return rooms.findById(roomId).orElseThrow(() -> new ResourceNotFoundException("Room not found"));
    }

    private Long resolveRenter(Long roomId, Long userId, Long renterId, Long landlordId) {
        if (userId.equals(landlordId)) {
            if (renterId == null || renterId.equals(landlordId)) {
                throw new BadRequestException("renterId is required for the landlord");
            }
            if (!messages.existsByRoomRoomIdAndRenterUserIdAndLandlordUserId(roomId, renterId, landlordId)) {
                throw new ResourceNotFoundException("Conversation not found");
            }
            return renterId;
        }
        if (renterId != null && !userId.equals(renterId)) {
            throw new ForbiddenException("Cannot access another user's conversation");
        }
        return userId;
    }

    private MessageResponseDTO response(DirectMessage message) {
        return new MessageResponseDTO(message.getMessageId(), message.getRoom().getRoomId(),
                message.getRenter().getUserId(), message.getSender().getUserId(),
                message.getSender().getFullName(), message.getContent(), message.getCreatedAt());
    }
}