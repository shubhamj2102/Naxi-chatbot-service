package com.Nexustart.Naxi_chat_service.request;

import lombok.Data;

@Data
public class CreateConversationRequest {
    private String title;
    private String userExternalId;
}
