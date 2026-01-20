
package com.Nexustart.Naxi_chat_service.services.impl;

import com.Nexustart.Naxi_chat_service.common.config.GeminiConfig;
import com.Nexustart.Naxi_chat_service.common.dto.ChatRole;
import com.Nexustart.Naxi_chat_service.common.dto.MessageDTO;
import com.Nexustart.Naxi_chat_service.common.dto.UserInfo;
import com.Nexustart.Naxi_chat_service.entity.Conversation;
import com.Nexustart.Naxi_chat_service.entity.Message;
import com.Nexustart.Naxi_chat_service.repository.ConversationRepository;
import com.Nexustart.Naxi_chat_service.repository.GeminiStoreRepository;
import com.Nexustart.Naxi_chat_service.repository.MessageRepository;
import com.Nexustart.Naxi_chat_service.request.ChatRequestBody;
import com.Nexustart.Naxi_chat_service.response.chat.ChatResponseBody;
import com.Nexustart.Naxi_chat_service.response.chat.ConversationListItemDTO;
import com.Nexustart.Naxi_chat_service.response.chat.MessageHistoryPage;
import com.Nexustart.Naxi_chat_service.response.chat.NewConversationResponse;
import com.Nexustart.Naxi_chat_service.services.ChatService;
import com.google.genai.Client;
import com.google.genai.types.Content;
import com.google.genai.types.FileSearch;
import com.google.genai.types.GenerateContentConfig;
import com.google.genai.types.GenerateContentResponse;
import com.google.genai.types.Part;
import com.google.genai.types.ThinkingConfig;
import com.google.genai.types.Tool;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.StringJoiner;


@Service
@RequiredArgsConstructor
public class ChatServiceImpl implements ChatService {

    private static final String NAXI_INSTRUCTION = """
        You are Naxi, the friendly AI assistant for NexusStart.
        Your job is to help new hires with their onboarding in Capgemini.
        Be concise, professional, and welcoming.
        """;

    private static final int MAX_HISTORY_MESSAGES = 30;
    private static final int MAX_PROMPT_CHARS = 12000;

    private final Client client;
    private final GeminiConfig geminiConfig;
    private final GeminiStoreRepository geminiStoreRepository;

    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;

    @Override
    @Transactional
    public ChatResponseBody getNaxiResponse(ChatRequestBody chatRequestBody) {

        String userId = extractUserId();
        String status = extractUserStatus();

        // 1) Load or create conversation for the authenticated user
        Conversation conv = loadOrCreateConversation(chatRequestBody.getConversationId(), userId);

        // 2) Save USER message
        saveUserMessage(conv, chatRequestBody.getMessage());

        // 3) Resolve authorized file-search stores
        List<String> authorizedStoreIds = geminiStoreRepository.findStoreIdsByStatus(
                status != null ? status : "ANY");

        GenerateContentConfig contentConfig = buildContentConfig(authorizedStoreIds);

        // 4) Load message history (last N messages)
        List<Message> history = messageRepository
                .findTop30ByConversationOrderByTimestampAsc(conv);

        String prompt = buildPrompt(history);

        // 5) Call Gemini model
        GenerateContentResponse response = client.models.generateContent(
                geminiConfig.getModelName(),
                prompt,
                contentConfig);

        String aiReply = extractReply(response);

        // 6) Save ASSISTANT message
        saveAssistantMessage(conv, aiReply);

        // 7) For new conversations: auto-generate title from first user message
        ensureTitle(conv, history);

        return buildResponse(conv.getId(), aiReply);
    }

    /* -------------------------------------------------------------
     * PRIVATE HELPER METHODS (clean & readable)
     * ------------------------------------------------------------- */

    private Conversation loadOrCreateConversation(Long conversationId, String userId) {

        if (conversationId != null) {
            return conversationRepository
                    .findByIdAndUserId(conversationId, userId)
                    .orElseThrow(() -> new IllegalArgumentException("Conversation not found for user"));
        }

        Conversation c = new Conversation();
        c.setUserId(userId);
        return conversationRepository.save(c);
    }

    private void saveUserMessage(Conversation conv, String text) {
        Message msg = new Message();
        msg.setConversation(conv);
        msg.setRole(ChatRole.USER);
        msg.setContent(safe(text));
        messageRepository.save(msg);
    }

    private void saveAssistantMessage(Conversation conv, String reply) {
        Message ai = new Message();
        ai.setConversation(conv);
        ai.setRole(ChatRole.ASSISTANT);
        ai.setContent(safe(reply));
        messageRepository.save(ai);
    }


    private void ensureTitle(Conversation conv, List<Message> history) {
        // Only auto-title if conversation is still default/blank
        if (conv.getTitle() == null || conv.getTitle().isBlank() || "New chat".equals(conv.getTitle())) {

            if (!history.isEmpty()) {
                // Oldest message in this conversation
                Message first = history.get(0);

                // Optional: only title from a USER message
                if (first.getRole() == ChatRole.USER) {
                    String title = autoTitle(first.getContent());
                    conv.setTitle(title);
                    conversationRepository.save(conv); // persists updated title
                }
            }
        }
    }

    private String autoTitle(String text) {
        if (text == null) return "Chat";
        text = text.trim();
        if (text.length() > 40) return text.substring(0, 40) + "...";
        return text;
    }

    private ChatResponseBody buildResponse(Long conversationId, String reply) {
        return ChatResponseBody.builder()
                .conversationId(conversationId)
                .reply(reply)
                .timestamp(LocalDateTime.now())
                .build();
    }

    private String buildPrompt(List<Message> history) {
        StringJoiner joiner = new StringJoiner("\n");

        joiner.add("The following is a conversation between USER and ASSISTANT.");
        joiner.add("Use the history to answer the final user input concisely.");

        for (Message m : history) {
            joiner.add(m.getRole() + ": " + m.getContent());
            if (joiner.length() > MAX_PROMPT_CHARS) break;
        }

        String prompt = joiner.toString();
        if (prompt.length() > MAX_PROMPT_CHARS) {
            prompt = prompt.substring(prompt.length() - MAX_PROMPT_CHARS);
        }
        return prompt;
    }

    private String extractReply(GenerateContentResponse resp) {
        if (resp != null && resp.text() != null && !resp.text().isBlank()) {
            return resp.text();
        }
        return "I'm sorry, I couldn't determine an answer.";
    }

    private String extractUserId() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        return ((UserInfo) principal).userId();
    }

    private String extractUserStatus() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        return ((UserInfo) principal).status();
    }

    private String safe(String s) {
        if (s == null) return "";
        if (s.length() > 8000) return s.substring(0, 8000) + " ...";
        return s;
    }


    private GenerateContentConfig buildContentConfig(List<String> authorizedStoreIds) {
        boolean hasStores = authorizedStoreIds != null && !authorizedStoreIds.isEmpty();

        // Base system instruction
        String systemText = NAXI_INSTRUCTION;

        // Optional: if KB is unavailable, gently inform the assistant so it answers generally
        if (!hasStores) {
            systemText = systemText + "\n\nNote: The enterprise knowledge base is not available for this user. " +
                    "Answer using your general knowledge and the conversation context. " +
                    "Do not claim to cite internal documents.";
        }

        ThinkingConfig thinking = ThinkingConfig.builder()
                .thinkingBudget(geminiConfig.getThinkingBudget())
                .build();

        if (!hasStores) {
            // No tools → general response only
            return GenerateContentConfig.builder()
                    .systemInstruction(Content.fromParts(Part.fromText(systemText)))
                    .thinkingConfig(thinking)
                    .build();
        }

        // With File Search tool restricted to authorized stores
        Tool fileSearchTool = Tool.builder()
                .fileSearch(FileSearch.builder()
                        .fileSearchStoreNames(authorizedStoreIds)
                        .build())
                .build();

        return GenerateContentConfig.builder()
                .systemInstruction(Content.fromParts(Part.fromText(systemText)))
                .tools(List.of(fileSearchTool))
                .thinkingConfig(thinking)
                .build();
    }



    @Override
    public MessageHistoryPage getMessages(Long conversationId, int page, int size) {

        String userId=extractUserId();
        Conversation conv = conversationRepository
                .findByIdAndUserId(conversationId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Conversation not found"));

        Pageable pageable = PageRequest.of(page, size);

        Page<Message> msgPage = messageRepository
                .findByConversationOrderByTimestampDesc(conv, pageable);

        List<MessageDTO> messageList = msgPage.getContent()
                .stream()
                .map(message -> MessageDTO.builder()
                        .id(message.getId())
                        .role(message.getRole())
                        .content(message.getContent())
                        .timestamp(message.getTimestamp())
                        .build())
                .toList();

        return MessageHistoryPage.builder()
                .messages(messageList)
                .lastPage(msgPage.isLast())
                .build();
    }

    @Override
    public Page<ConversationListItemDTO> conversationList(int page, int size, String searchText) {
        // Always trust SecurityContext for user scoping
        String userId = extractUserId();

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "updatedAt"));

        Page<Conversation> convPage = (searchText == null || searchText.isBlank())
                ? conversationRepository.findByUserIdOrderByUpdatedAtDesc(userId, pageable)
                : conversationRepository.findByUserIdAndTitleContainingIgnoreCaseOrderByUpdatedAtDesc(userId, searchText.trim(), pageable);

        return convPage.map(this::toListItemDTO);
    }

    private ConversationListItemDTO toListItemDTO(Conversation conversation) {
        Optional<Message> last = messageRepository.findTop1ByConversationOrderByTimestampDesc(conversation);
        String preview = last.map(Message::getContent).map(this::ellipsize).orElse(null);
        return ConversationListItemDTO.builder()
                .id(conversation.getId())
                .title(conversation.getTitle())
                .updatedAt(conversation.getUpdatedAt())
                .lastMessagePreview(preview)
                .lastMessageAt(last.map(Message::getTimestamp).orElse(conversation.getUpdatedAt()))
                .build();
    }

    private String ellipsize(String s) {
        if (s == null) return null;
        s = s.replaceAll("\\s+", " ").trim();
        return s.length() > 80 ? s.substring(0, 80) + "…" : s;
    }



    @Transactional
    @Override
    public NewConversationResponse createNewConversation() {
        String userId = extractUserId();

        Conversation conversation = new Conversation();
        conversation.setUserId(userId);
        // title defaults to "New chat" via @PrePersist if not set.
        conversation = conversationRepository.save(conversation);

        return NewConversationResponse.builder()
                .id(conversation.getId())
                .title(conversation.getTitle())
                .createdAt(conversation.getCreatedAt())
                .updatedAt(conversation.getUpdatedAt())
                .build();
    }


    @Transactional
    @Override
    public void deleteConversation(Long conversationId) {
        String userId = extractUserId(); // from SecurityContext

        Conversation conv = conversationRepository.findByIdAndUserId(conversationId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Conversation not found for user"));

        conversationRepository.delete(conv);
    }
}




