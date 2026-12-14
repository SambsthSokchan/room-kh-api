package com.roomkh.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class MessageRequestDTO {
    @NotNull
    private Long roomId;
    private Long renterId;
    @NotBlank
    @Size(max = 5000)
    private String content;
}