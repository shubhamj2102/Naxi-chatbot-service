package com.Nexustart.Naxi_chat_service.response.chat;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Builder
public class ChatResponseBody {
    private Long conversationId;
    private String reply;
    private LocalDateTime timestamp;

}
