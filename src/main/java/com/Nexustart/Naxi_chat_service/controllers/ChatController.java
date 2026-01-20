package com.Nexustart.Naxi_chat_service.controllers;

import com.Nexustart.Naxi_chat_service.request.ChatRequestBody;
import com.Nexustart.Naxi_chat_service.response.chat.ChatResponseBody;
import com.Nexustart.Naxi_chat_service.response.chat.ConversationListItemDTO;
import com.Nexustart.Naxi_chat_service.response.chat.MessageHistoryPage;
import com.Nexustart.Naxi_chat_service.response.chat.NewConversationResponse;
import com.Nexustart.Naxi_chat_service.services.ChatService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("api/v1/naxi/chat")
public class ChatController {

    @Autowired
    private ChatService chatService;

    @PostMapping("/ask")
    public ResponseEntity<ChatResponseBody> askNaxi(@RequestBody ChatRequestBody request) {
        // get the naxi Response;
        ChatResponseBody chatResponse= chatService.getNaxiResponse(request);
        return ResponseEntity.ok(chatResponse);
    }


    @GetMapping("/conversations/{conversationId}/messages")
    public ResponseEntity<MessageHistoryPage> getHistory(
            @PathVariable Long conversationId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {

        return ResponseEntity.ok(chatService.getMessages(conversationId, page, size));
    }


    @GetMapping("/conversations")
    public ResponseEntity<Page<ConversationListItemDTO>> listConversations(
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size,
            @RequestParam(name = "searchText", required = false) String searchText
    ) {
        Page<ConversationListItemDTO> conversationList = chatService.conversationList(page, size, searchText);
        return ResponseEntity.ok(conversationList);
    }

    @PostMapping("/conversations/new")
    public ResponseEntity<NewConversationResponse> createNewConversation() {
        NewConversationResponse newConversation = chatService.createNewConversation();

        URI location = ServletUriComponentsBuilder
                .fromCurrentContextPath()
                .path("/api/v1/naxi/chat/conversations/{conversationId}/messages")
                .buildAndExpand(newConversation.getId())
                .toUri();

        return ResponseEntity.created(location).body(newConversation);
    }


    @DeleteMapping("/conversations/{conversationId}")
    public ResponseEntity<Void> deleteConversation(@PathVariable Long conversationId) {
        chatService.deleteConversation(conversationId);
        return ResponseEntity.noContent().build(); // HTTP 204
    }
}
