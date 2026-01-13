package com.Nexustart.Naxi_chat_service.controllers;

import com.Nexustart.Naxi_chat_service.request.ChatRequestBody;
import com.Nexustart.Naxi_chat_service.response.chat.ChatResponseBody;
import com.Nexustart.Naxi_chat_service.services.ChatService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("api/v1/naxi/chat")
public class ChatController {

    @Autowired
    private ChatService chatService;

    @PostMapping("/ask")
    public ResponseEntity<ChatResponseBody> askNaxi(
            @RequestHeader("X-User-ID") String userId,       // Custom Header
            @RequestHeader("X-Session-ID") String sessionId, // Custom Header
            @RequestBody ChatRequestBody request                // Body (now only contains the message)
    ) {

        // TO-DO Validate session id with Authorization service

        // get the naxi Response;
        ChatResponseBody chatResponse= chatService.getNaxiResponse(request);
        return ResponseEntity.ok(chatResponse);
    }
}
