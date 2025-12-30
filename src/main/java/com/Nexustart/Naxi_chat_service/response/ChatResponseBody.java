package com.Nexustart.Naxi_chat_service.response;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Getter
@Setter
@Builder
public class ChatResponseBody {
    private String reply;
    private LocalDateTime timestamp;
}
