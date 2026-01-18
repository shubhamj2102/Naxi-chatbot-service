package com.Nexustart.Naxi_chat_service.services.impl;

import com.Nexustart.Naxi_chat_service.common.config.GeminiConfig;
import com.Nexustart.Naxi_chat_service.common.dto.UserInfo;
import com.Nexustart.Naxi_chat_service.repository.GeminiStoreRepository;
import com.Nexustart.Naxi_chat_service.request.ChatRequestBody;
import com.Nexustart.Naxi_chat_service.response.chat.ChatResponseBody;
import com.Nexustart.Naxi_chat_service.services.ChatService;
import com.google.genai.Client;
import com.google.genai.Pager;
import com.google.genai.types.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class ChatServiceImpl implements ChatService {

    private static final String NAXI_INSTRUCTION = "You are Naxi, the friendly AI assistant for NexusStart. " +
            "Your job is to help new hires with their onboarding in Capgemini. " +
            "Be concise, professional, and welcoming.";

    private final Client client;
    private final GeminiConfig geminiConfig;
    private final GeminiStoreRepository geminiStoreRepository;


    @Override
    public ChatResponseBody getNaxiResponse(ChatRequestBody chatRequestBody) {
        String status = getUserStatus(); // Methods already present in your code

        // 1. Fetch authorized stores from DB based on User Status
        // If status is null, we fallback to 'ANY' only
        List<String> authorizedStoreIds = geminiStoreRepository.findStoreIdsByStatus(
                status != null ? status : "ANY"
        );

        // 2. Defensive check
        if (authorizedStoreIds.isEmpty()) {
            return ChatResponseBody.builder()
                    .reply("I don't have access to the knowledge base for your current status. Please contact HR.")
                    .timestamp(LocalDateTime.now())
                    .build();
        }

        // 3. Build Tool using only authorized stores
        Tool fileSearchTool = Tool.builder()
                .fileSearch(FileSearch.builder()
                        .fileSearchStoreNames(authorizedStoreIds)
                        .build())
                .build();

        // 4. Content Configuration
        GenerateContentConfig contentConfig = GenerateContentConfig.builder()
                .systemInstruction(Content.fromParts(Part.fromText(NAXI_INSTRUCTION)))
                .tools(List.of(fileSearchTool))
                .thinkingConfig(ThinkingConfig.builder()
                        .thinkingBudget(geminiConfig.getThinkingBudget())
                        .build())
                .build();

        // 5. Call Model
        GenerateContentResponse response = client.models.generateContent(
                geminiConfig.getModelName(),
                chatRequestBody.getMessage(),
                contentConfig
        );

        return ChatResponseBody.builder()
                .reply(extractReply(response))
                .timestamp(LocalDateTime.now())
                .build();
    }

    private String extractReply(GenerateContentResponse response) {
        if (response != null && response.text() != null && !response.text().isBlank()) {
            return response.text();
        }
        return "I'm sorry, I couldn't find an answer to that in our documents.";
    }


    private String getUserStatus() {
        try {
            var auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth == null) return null;

            Object principal = auth.getPrincipal();

            // When user-service set it, it is a UserInfo object
            if (principal instanceof UserInfo userInfo) {
                return userInfo.status();   // Because your record is: new UserInfo(id,email,role,status)
            }

            return null;
        } catch (Exception e) {
            return null;
        }
    }



    /** Extracts the first ROLE_* authority and normalizes it (removes "ROLE_"). */
    private String getCurrentRole() {
        try {
            var auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth == null) return null;

            // 1️⃣ Preferred source: your UserInfo principal
            Object principal = auth.getPrincipal();
            if (principal instanceof UserInfo userInfo) {
                return userInfo.role();  // Already without ROLE_ prefix
            }

            // 2️⃣ Fallback: read authorities
            return auth.getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority)
                    .filter(Objects::nonNull)
                    .map(authStr -> authStr.startsWith("ROLE_")
                            ? authStr.substring("ROLE_".length())
                            : authStr)
                    .findFirst()
                    .orElse(null);

        } catch (Exception e) {
            return null;
        }
    }

}