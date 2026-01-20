package com.Nexustart.Naxi_chat_service.services;

import com.Nexustart.Naxi_chat_service.request.ChatRequestBody;
import com.Nexustart.Naxi_chat_service.response.chat.ChatResponseBody;
import com.Nexustart.Naxi_chat_service.response.chat.ConversationListItemDTO;
import com.Nexustart.Naxi_chat_service.response.chat.MessageHistoryPage;
import com.Nexustart.Naxi_chat_service.response.chat.NewConversationResponse;
import org.springframework.data.domain.Page;
import org.springframework.transaction.annotation.Transactional;

public interface ChatService {

    ChatResponseBody getNaxiResponse(ChatRequestBody chatRequestBody);

    MessageHistoryPage getMessages(Long conversationId, int page, int size);

    Page<ConversationListItemDTO> conversationList(int page, int size, String searchText);

    NewConversationResponse createNewConversation();

    @Transactional
    void deleteConversation(Long conversationId);
}
