package com.Nexustart.Naxi_chat_service.services.impl;

import com.Nexustart.Naxi_chat_service.common.config.GeminiConfig;
import com.Nexustart.Naxi_chat_service.request.ChatRequestBody;
import com.Nexustart.Naxi_chat_service.response.chat.ChatResponseBody;
import com.Nexustart.Naxi_chat_service.services.ChatService;
import com.google.genai.Client;
import com.google.genai.types.*;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ChatServiceImpl implements ChatService {

    private static final String NAXI_INSTRUCTION = "You are Naxi, the friendly AI assistant for NexusStart. " +
            "Your job is to help new hires with their onboarding. " +
            "Be concise, professional, and welcoming.";

    private final Client client;
    private final GeminiConfig geminiConfig;

    public ChatServiceImpl(Client client, GeminiConfig geminiConfig) {
        this.client = client;
        this.geminiConfig = geminiConfig;
    }

    @Override
    public ChatResponseBody getNaxiResponse(ChatRequestBody chatRequestBody) {

        String userPrompt = chatRequestBody.getMessage();

        String model = geminiConfig.getModelName();

        // 1. Create the FileSearch tool using your static ID
        Tool fileSearchTool = Tool.builder()
                .fileSearch(FileSearch.builder()
                        .fileSearchStoreNames(List.of(geminiConfig.getFileStoreName()))
                        .build())
                .build();

        // 1. Configure Naxi's personality and behavior
        GenerateContentConfig contentConfig = GenerateContentConfig.builder()
                .systemInstruction(Content.fromParts(Part.fromText(
                        NAXI_INSTRUCTION
                )))
                // Disables thinking to keep the response fast for the demo
                .thinkingConfig(ThinkingConfig.builder().thinkingBudget(geminiConfig.getThinkingBudget()).build())
                .tools(List.of(fileSearchTool))
                .build();

        // 2. Call the model
        GenerateContentResponse response = client.models.generateContent(
                model,
                userPrompt,
                contentConfig
        );
        // 3. Return the text content
        return ChatResponseBody.builder().reply(response.text()).timestamp(LocalDateTime.now()).build();

    }
}