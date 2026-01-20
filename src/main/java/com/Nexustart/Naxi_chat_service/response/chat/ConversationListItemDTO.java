package com.Nexustart.Naxi_chat_service.response.chat;

import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ConversationListItemDTO {
    private Long id;
    private String title;
    private LocalDateTime updatedAt;
    private String lastMessagePreview;
    private LocalDateTime lastMessageAt;
}
