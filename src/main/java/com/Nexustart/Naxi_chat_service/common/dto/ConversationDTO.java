package com.Nexustart.Naxi_chat_service.common.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

/**
 * DTO for Chat Conversations.
 * Used to group individual messages into a single thread/session.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConversationDTO {

    private Long id;

    /**
     * User-friendly title for the chat (e.g., "Onboarding Questions")
     */
    private String title;

    /**
     * Status of the conversation (e.g., "ACTIVE", "ARCHIVED")
     */
    private String status;

    private OffsetDateTime createdAt;

    private OffsetDateTime updatedAt;
}
