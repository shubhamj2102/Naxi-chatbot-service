package com.Nexustart.Naxi_chat_service.common.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * DTO for Chat History messages.
 * Sequence is used to ensure correct ordering in the UI.
 */

@Data
@Builder
public class MessageDTO {
    private Long id;
    private ChatRole role;
    private String content;
    private LocalDateTime timestamp;
}

