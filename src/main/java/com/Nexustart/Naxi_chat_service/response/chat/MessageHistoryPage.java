package com.Nexustart.Naxi_chat_service.response.chat;

import com.Nexustart.Naxi_chat_service.common.dto.MessageDTO;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class MessageHistoryPage {
    private List<MessageDTO> messages;
    private boolean lastPage;
}
