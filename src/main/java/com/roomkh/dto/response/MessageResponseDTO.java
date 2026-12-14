package com.roomkh.dto.response;

import java.time.OffsetDateTime;

public record MessageResponseDTO(Long messageId, Long roomId, Long renterId, Long senderId,
                                 String senderName, String content, OffsetDateTime createdAt) {
}