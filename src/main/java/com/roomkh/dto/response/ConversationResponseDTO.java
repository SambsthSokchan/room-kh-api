package com.roomkh.dto.response;

import java.time.OffsetDateTime;

public record ConversationResponseDTO(Long roomId, Long renterId, String roomTitle, String peerName,
                                      String lastMessage, OffsetDateTime updatedAt) {
}