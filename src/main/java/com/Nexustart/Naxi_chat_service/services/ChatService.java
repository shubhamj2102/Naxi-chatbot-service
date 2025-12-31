package com.Nexustart.Naxi_chat_service.services;

import com.Nexustart.Naxi_chat_service.request.ChatRequestBody;
import com.Nexustart.Naxi_chat_service.response.chat.ChatResponseBody;

public interface ChatService {

    ChatResponseBody getNaxiResponse(ChatRequestBody chatRequestBody);
}
