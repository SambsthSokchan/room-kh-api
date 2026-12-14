package com.roomkh.controller;

import com.roomkh.dto.request.MessageRequestDTO;
import com.roomkh.dto.response.ApiResponseDTO;
import com.roomkh.dto.response.ConversationResponseDTO;
import com.roomkh.dto.response.MessageResponseDTO;
import com.roomkh.security.CustomUserDetails;
import com.roomkh.service.MessageService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/messages")
@RequiredArgsConstructor
public class MessageController {
    private final MessageService messageService;

    @GetMapping("/conversations")
    public ResponseEntity<ApiResponseDTO<List<ConversationResponseDTO>>> getConversations(
            @AuthenticationPrincipal CustomUserDetails principal) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Conversations loaded",
                messageService.getConversations(principal.getUser().getUserId())));
    }

    @GetMapping("/room/{roomId}")
    public ResponseEntity<ApiResponseDTO<List<MessageResponseDTO>>> getRoomMessages(
            @PathVariable("roomId") Long roomId,
            @RequestParam(value = "renterId", required = false) Long renterId,
            @AuthenticationPrincipal CustomUserDetails principal) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Messages loaded",
                messageService.getRoomMessages(roomId, principal.getUser().getUserId(), renterId)));
    }

    @PostMapping
    public ResponseEntity<ApiResponseDTO<MessageResponseDTO>> sendMessage(
            @AuthenticationPrincipal CustomUserDetails principal, @Valid @RequestBody MessageRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponseDTO.ok("Message sent",
                messageService.sendMessage(principal.getUser().getUserId(), request)));
    }
}