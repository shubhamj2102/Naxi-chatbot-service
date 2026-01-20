package com.Nexustart.Naxi_chat_service.request;

import lombok.Getter;

@Getter
public class ChatRequestBody {

   private Long conversationId;      // null => start new conversation
   private String message;       // user input
}
