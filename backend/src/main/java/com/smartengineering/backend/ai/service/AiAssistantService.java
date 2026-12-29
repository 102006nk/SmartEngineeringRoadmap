package com.smartengineering.backend.ai.service;

import com.smartengineering.backend.ai.client.GeminiClient;
import com.smartengineering.backend.ai.client.GeminiClient.ChatTurn;
import com.smartengineering.backend.ai.client.GeminiClient.GeminiRequest;
import com.smartengineering.backend.ai.client.GeminiClient.GeminiResponse;
import com.smartengineering.backend.ai.client.GeminiExceptions.AiRateLimitException;
import com.smartengineering.backend.ai.context.AiContextService;
import com.smartengineering.backend.ai.context.AiContextService.StudentSnapshot;
import com.smartengineering.backend.ai.dao.AiConversationDAO;
import com.smartengineering.backend.ai.dao.AiConversationDAO.ConversationRecord;
import com.smartengineering.backend.ai.dao.AiConversationDAO.MessageRecord;
import com.smartengineering.backend.ai.dao.AiUsageDAO;
import com.smartengineering.backend.ai.dto.AiDtos.AssistantChatRequest;
import com.smartengineering.backend.ai.dto.AiDtos.AssistantChatResponse;
import com.smartengineering.backend.ai.dto.AiDtos.ConversationDetailResponse;
import com.smartengineering.backend.ai.dto.AiDtos.ConversationMessage;
import com.smartengineering.backend.ai.dto.AiDtos.ConversationSummary;
import com.smartengineering.backend.ai.dto.AiDtos.DataSource;
import com.smartengineering.backend.ai.prompt.AiPromptBuilder;
import com.smartengineering.backend.ai.security.AiRateLimiter;

import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
@Profile("!roadmap")
public class AiAssistantService {

    private static final int MAX_HISTORY_MESSAGES = 32;

    private final AiContextService contextService;
    private final AiConversationDAO conversationDAO;
    private final AiUsageDAO usageDAO;
    private final GeminiClient geminiClient;
    private final AiRateLimiter rateLimiter;

    public AiAssistantService(
            AiContextService contextService,
            AiConversationDAO conversationDAO,
            AiUsageDAO usageDAO,
            GeminiClient geminiClient,
            AiRateLimiter rateLimiter) {
        this.contextService = contextService;
        this.conversationDAO = conversationDAO;
        this.usageDAO = usageDAO;
        this.geminiClient = geminiClient;
        this.rateLimiter = rateLimiter;
    }

    public AssistantChatResponse chat(long userId, AssistantChatRequest request) {
        if (request.subjectId() != null && contextService.findSubject(request.subjectId()).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Subject not found.");
        }
        if (request.careerId() != null && contextService.findCareer(request.careerId()).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Career not found.");
        }
        ConversationRecord existingConversation = null;
        if (request.conversationId() != null) {
            existingConversation = conversationDAO.findByIdAndUser(request.conversationId(), userId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Conversation not found."));
        }

        if (!geminiClient.isReady()) {
            usageDAO.record(userId, "ASSISTANT_CHAT", DataSource.GEMINI_AI.name(),
                    geminiClient.modelName(), null, null, 0, "ERROR");
            throw new com.smartengineering.backend.ai.client.GeminiExceptions.AiUnavailableException(
                    "Google Gemini AI is currently disabled or not configured on the backend."
            );
        }

        try {
            rateLimiter.checkAndAcquire(userId);
        } catch (AiRateLimitException exception) {
            usageDAO.record(userId, "ASSISTANT_CHAT", DataSource.GEMINI_AI.name(),
                    geminiClient.modelName(), null, null, 0, "RATE_LIMITED");
            throw exception;
        }

        ConversationRecord conversation = existingConversation;
        if (conversation == null) {
            String title = buildTitle(request.message());
            long newId = conversationDAO.createConversation(
                    userId, title, request.subjectId(), request.careerId()
            );
            conversation = conversationDAO.findByIdAndUser(newId, userId)
                    .orElseThrow();
        }

        boolean includeAcademicContext =
                Boolean.TRUE.equals(request.includeProgressContext());
        Integer subjectId = request.subjectId() != null
                ? request.subjectId()
                : conversation.subjectId();
        Integer careerId = request.careerId() != null
                ? request.careerId()
                : conversation.careerId();
        StudentSnapshot snapshot = null;
        String academicLevel = "General undergraduate engineering";
        if (includeAcademicContext) {
            snapshot = contextService.buildStudentSnapshot(
                    userId, subjectId, careerId, LocalDate.now()
            );
            academicLevel = contextService.resolveAcademicLevel(
                    snapshot.profile(), snapshot.selectedSubject()
            );
        }

        List<MessageRecord> history = conversationDAO.findMessages(
                conversation.conversationId(), MAX_HISTORY_MESSAGES
        );
        List<ChatTurn> turns = new ArrayList<>();
        for (MessageRecord message : history) {
            turns.add(new ChatTurn(message.role(), message.content()));
        }
        String wrappedUserMessage = "<user_input>\n" + request.message().trim() + "\n</user_input>";
        turns.add(new ChatTurn("user", wrappedUserMessage));

        String systemInstruction = AiPromptBuilder.assistantSystemInstruction(
                snapshot, academicLevel, includeAcademicContext
        );
        long start = System.currentTimeMillis();
        GeminiResponse response;
        try {
            response = geminiClient.generate(
                    GeminiRequest.chat(systemInstruction, turns, 0.4)
            );
            if (response.text() == null || response.text().isBlank()) {
                throw new com.smartengineering.backend.ai.client.GeminiExceptions.AiInvalidResponseException(
                        "Gemini AI returned an empty assistant reply."
                );
            }
            long latency = System.currentTimeMillis() - start;
            usageDAO.record(userId, "ASSISTANT_CHAT", DataSource.DATABASE_PLUS_AI.name(),
                    response.modelName(), response.promptTokens(), response.outputTokens(),
                    latency, "SUCCESS");
        } catch (RuntimeException exception) {
            long latency = System.currentTimeMillis() - start;
            usageDAO.record(userId, "ASSISTANT_CHAT", DataSource.DATABASE_PLUS_AI.name(),
                    geminiClient.modelName(), null, null, latency, "ERROR");
            throw exception;
        }

        conversationDAO.addMessage(
                conversation.conversationId(), "USER", request.message().trim(),
                DataSource.DATABASE.name(), null, null, null
        );
        conversationDAO.addMessage(
                conversation.conversationId(), "ASSISTANT", response.text(),
                DataSource.DATABASE_PLUS_AI.name(), response.modelName(),
                response.promptTokens(), response.outputTokens()
        );

        return new AssistantChatResponse(
                conversation.conversationId(),
                response.text(),
                DataSource.DATABASE_PLUS_AI,
                response.modelName(),
                response.promptTokens(),
                response.outputTokens()
        );
    }

    public List<ConversationSummary> listConversations(long userId) {
        return conversationDAO.findAllByUser(userId, 50).stream()
                .map(c -> new ConversationSummary(
                        c.conversationId(), c.title(), c.subjectId(), c.careerId(),
                        c.createdAt(), c.updatedAt()
                ))
                .toList();
    }

    public ConversationDetailResponse getConversation(long userId, long conversationId) {
        ConversationRecord conversation = conversationDAO.findByIdAndUser(conversationId, userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Conversation not found."));
        List<ConversationMessage> messages = conversationDAO.findMessages(conversationId, 200).stream()
                .map(m -> new ConversationMessage(
                        m.messageId(), m.role(), m.content(),
                        m.sourceMode(), m.modelName(), m.createdAt()
                ))
                .toList();
        return new ConversationDetailResponse(
                conversation.conversationId(),
                conversation.title(),
                conversation.subjectId(),
                conversation.careerId(),
                conversation.createdAt(),
                conversation.updatedAt(),
                messages
        );
    }

    public void deleteConversation(long userId, long conversationId) {
        if (!conversationDAO.deleteByIdAndUser(conversationId, userId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Conversation not found.");
        }
    }

    private static String buildTitle(String message) {
        String trimmed = message.trim().replaceAll("\\s+", " ");
        return trimmed.length() > 60 ? trimmed.substring(0, 57) + "..." : trimmed;
    }
}
