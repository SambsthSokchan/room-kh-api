package com.roomkh.dto.request;

import com.roomkh.enums.LanguageType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpdateProfileRequestDTO {
    @NotBlank
    @Size(max = 100)
    private String fullName;

    @Size(max = 20)
    private String phoneNumber;

    @NotNull
    private LanguageType language;
}