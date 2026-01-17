package com.Nexustart.Naxi_chat_service.services.impl;

import com.Nexustart.Naxi_chat_service.common.config.GeminiConfig;
import com.Nexustart.Naxi_chat_service.common.dto.UserInfo;
import com.Nexustart.Naxi_chat_service.request.ChatRequestBody;
import com.Nexustart.Naxi_chat_service.response.chat.ChatResponseBody;
import com.Nexustart.Naxi_chat_service.services.ChatService;
import com.google.genai.Client;
import com.google.genai.Pager;
import com.google.genai.types.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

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

        String status = getUserStatus(); // e.g., "AwaitingOffer", "Joined"

        // --- 2) Build metadata filter (AIP-160 syntax) based on available claims ---
        // If nothing is available, default to "PUBLIC" convention (tag public docs with allowed_roles=["PUBLIC"])
      //String metadataFilter = buildMetadataFilter( status);



// 2) Get ALL store names (full resource names)
        List<String> allStoreFullNames = listAllStoreFullNames();

        // Defensive: if no stores, reply early
        if (allStoreFullNames.isEmpty()) {
            return ChatResponseBody.builder()
                    .reply("I couldn’t find information I’m allowed to use for your profile. "
                            + "Please refine your question or contact HR.")
                    .timestamp(LocalDateTime.now())
                    .build();
        }

        // 3) Build FileSearch tool with ALL stores + optional metadata filter
        FileSearch.Builder fsBuilder = FileSearch.builder()
                .fileSearchStoreNames(allStoreFullNames);


//        if (!metadataFilter.isBlank()) {
//            fsBuilder = fsBuilder.metadataFilter(metadataFilter);
//        }

        Tool fileSearchTool = Tool.builder()
                .fileSearch(fsBuilder.build())
                .build();

        // --- 4) Configure system instruction + tools (+ optional thinking budget) ---
        GenerateContentConfig contentConfig = GenerateContentConfig.builder()
                .systemInstruction(Content.fromParts(Part.fromText(NAXI_INSTRUCTION)))
                .thinkingConfig(ThinkingConfig.builder()
                        .thinkingBudget(geminiConfig.getThinkingBudget())
                        .build())
                .tools(List.of(fileSearchTool))
                .build();

        // --- 5) Call the model ---
        GenerateContentResponse response = client.models.generateContent(
                model,
                userPrompt,
                contentConfig
        );

        // --- 6) Return reply (fallback if empty) ---
        String reply = (response != null && response.text() != null && !response.text().isBlank())
                ? response.text()
                : "I couldn’t find information I’m allowed to use for your profile. "
                + "Please refine your question or contact HR.";

        return ChatResponseBody.builder()
                .reply(reply)
                .timestamp(LocalDateTime.now())
                .build();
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



    /**
     * Build AIP‑160 filter string, e.g.:
     *   allowed_roles = "EMPLOYEE" AND allowed_status = "AwaitingOffer"
     * If nothing is available, use a PUBLIC convention to prevent overexposure.
     */



    private String buildMetadataFilter(String status) {
        if (hasText(status)) {
            String s = escapeFilterValue(status);
            // This checks if 'allowed_status' contains the specific status OR 'ANY'
            return String.format("allowed_status:\"%s\" OR allowed_status:\"ANY\"", s);
        }
        return "allowed_status:\"ANY\"";
    }




    private static boolean hasText(String s) {
        return s != null && !s.isBlank();
    }




    /** Minimal escaper for filter literals. */

    private static String escapeFilterValue(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }




    private List<String> listAllStoreFullNames() {
        // If your SDK auto‑iterates pages via Pager, this collects all:
        Pager<FileSearchStore> pager = client.fileSearchStores.list(null);
        List<String> names = new ArrayList<>();
        for (FileSearchStore s : pager) {
            s.name().ifPresent(names::add); // full name like "fileSearchStores/xxx"
        }
        return names;
    }



}