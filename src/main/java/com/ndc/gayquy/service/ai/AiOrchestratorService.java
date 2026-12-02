package com.ndc.gayquy.service.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ndc.gayquy.common.enums.CheDoSoanBai;
import com.ndc.gayquy.common.enums.TenVaiTro;
import com.ndc.gayquy.common.exception.AppException;
import com.ndc.gayquy.common.exception.ErrorCode;
import com.ndc.gayquy.config.AiProperties;
import com.ndc.gayquy.dto.ai.AiChatRequest;
import com.ndc.gayquy.dto.ai.AiChatResponse;
import com.ndc.gayquy.dto.ai.CampaignDraftRequest;
import com.ndc.gayquy.dto.ai.CampaignDraftResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@RequiredArgsConstructor
public class AiOrchestratorService {

    private static final int MAX_HISTORY_ITEMS = 6;
    private static final int MAX_HISTORY_TEXT_LENGTH = 500;
    private static final long ONE_MINUTE_MS = 60_000L;

    private final AiContextBuilderService contextBuilderService;
    private final AiPromptBuilder promptBuilder;
    private final LlmClientService llmClientService;
    private final AiProperties aiProperties;
    private final ObjectMapper objectMapper;

    private final Map<Long, Deque<Long>> userRequestTimestamps = new ConcurrentHashMap<>();

    public AiChatResponse chat(Long userId, TenVaiTro role, AiChatRequest request) {
        validateAllowedChatRole(role);
        checkRateLimit(userId);

        String dbContext = contextBuilderService.buildContext(role, userId);
        String systemPrompt = promptBuilder.buildChatSystemPrompt(role, dbContext);

        List<Map<String, Object>> contents = buildConversationContents(request);
        String rawText = llmClientService.generateContent(systemPrompt, contents, true);

        return parseChatResponse(rawText);
    }

    public CampaignDraftResponse draftCampaign(Long userId, TenVaiTro role, CampaignDraftRequest request) {
        if (role != TenVaiTro.CANBO) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
        validateDraftRequest(request);
        checkRateLimit(userId);

        String systemPrompt = promptBuilder.buildCampaignDraftSystemPrompt();
        String userPrompt = promptBuilder.buildCampaignDraftUserPrompt(request);

        List<Map<String, Object>> contents = List.of(Map.of(
                "role", "user",
                "parts", List.of(Map.of("text", userPrompt))
        ));

        String rawText = llmClientService.generateContent(systemPrompt, contents, true);
        return parseCampaignDraftResponse(rawText);
    }

    private void validateAllowedChatRole(TenVaiTro role) {
        if (role != TenVaiTro.NHATAITRO && role != TenVaiTro.PHUHUYNH && role != TenVaiTro.CANBO) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
    }

    private void validateDraftRequest(CampaignDraftRequest request) {
        if (isBlank(request.getYeuCau())) {
            throw new AppException(ErrorCode.INVALID_KEY, "Yêu cầu soạn thảo không được để trống.");
        }
        CheDoSoanBai mode = request.getCheDo();
        if ((mode == CheDoSoanBai.REWRITE || mode == CheDoSoanBai.EXPAND) && isBlank(request.getNoiDungHienTai())) {
            throw new AppException(ErrorCode.INVALID_KEY, "Vui lòng cung cấp nội dung hiện tại để thực hiện chế độ " + mode.name() + ".");
        }
    }

    private void checkRateLimit(Long userId) {
        int maxPerMinute = Math.max(1, aiProperties.getRateLimitPerMinute());
        long now = System.currentTimeMillis();
        Deque<Long> deque = userRequestTimestamps.computeIfAbsent(userId, k -> new ArrayDeque<>());
        synchronized (deque) {
            while (!deque.isEmpty() && now - deque.peekFirst() > ONE_MINUTE_MS) {
                deque.pollFirst();
            }
            if (deque.size() >= maxPerMinute) {
                throw new AppException(ErrorCode.AI_RATE_LIMITED);
            }
            deque.addLast(now);
        }
    }

    private List<Map<String, Object>> buildConversationContents(AiChatRequest request) {
        List<Map<String, Object>> contents = new ArrayList<>();
        if (request.getLichSuGanNhat() != null) {
            request.getLichSuGanNhat().stream()
                    .limit(MAX_HISTORY_ITEMS)
                    .forEach(item -> {
                        if (item != null && !isBlank(item.getNoiDung())) {
                            String geminiRole = "USER".equalsIgnoreCase(item.getNguoiGui()) ? "user" : "model";
                            String cleanText = sanitizeAndTruncate(item.getNoiDung(), MAX_HISTORY_TEXT_LENGTH);
                            contents.add(Map.of(
                                    "role", geminiRole,
                                    "parts", List.of(Map.of("text", cleanText))
                            ));
                        }
                    });
        }
        contents.add(Map.of(
                "role", "user",
                "parts", List.of(Map.of("text", sanitizeAndTruncate(request.getTinNhan(), 1000)))
        ));
        return contents;
    }

    private AiChatResponse parseChatResponse(String rawText) {
        String cleaned = llmClientService.stripMarkdownJsonFence(rawText);
        try {
            JsonNode node = objectMapper.readTree(cleaned);
            String reply = node.path("traLoi").asText("");
            List<String> suggestions = new ArrayList<>();
            JsonNode suggestionsNode = node.path("goiYTiepTheo");
            if (suggestionsNode.isArray()) {
                for (JsonNode s : suggestionsNode) {
                    if (s.isTextual() && !s.asText().isBlank()) {
                        suggestions.add(s.asText().trim());
                    }
                }
            }
            if (!reply.isBlank()) {
                return AiChatResponse.builder()
                        .traLoi(reply.trim())
                        .thoiGian(LocalDateTime.now())
                        .goiYTiepTheo(suggestions)
                        .build();
            }
        } catch (Exception ex) {
            log.debug("Phản hồi chat không phải JSON chuẩn, fallback về text thuần: {}", ex.getMessage());
        }

        return AiChatResponse.builder()
                .traLoi(rawText.trim())
                .thoiGian(LocalDateTime.now())
                .goiYTiepTheo(Collections.emptyList())
                .build();
    }

    private CampaignDraftResponse parseCampaignDraftResponse(String rawText) {
        String cleaned = llmClientService.stripMarkdownJsonFence(rawText);
        try {
            JsonNode node = objectMapper.readTree(cleaned);
            List<String> missingItems = new ArrayList<>();
            JsonNode missingNode = node.path("thongTinConThieu");
            if (missingNode.isArray()) {
                for (JsonNode item : missingNode) {
                    if (item.isTextual() && !item.asText().isBlank()) {
                        missingItems.add(item.asText().trim());
                    }
                }
            }

            String tieuDe = node.path("tieuDeGoiY").asText("").trim();
            String noiDung = node.path("noiDungGoiY").asText("").trim();
            if (tieuDe.isBlank() && noiDung.isBlank()) {
                throw new AppException(ErrorCode.AI_INVALID_RESPONSE);
            }

            return CampaignDraftResponse.builder()
                    .tieuDeGoiY(tieuDe)
                    .noiDungGoiY(noiDung)
                    .mucTieuGoiY(node.path("mucTieuGoiY").asText("Cần cán bộ xác định cụ thể").trim())
                    .mucDoDayDu(node.path("mucDoDayDu").asText("CAN_BO_SUNG").trim())
                    .thongTinConThieu(missingItems)
                    .ghiChu(node.path("ghiChu").asText("Nội dung nháp do AI gợi ý, vui lòng kiểm tra lại trước khi lưu hoặc gửi duyệt.").trim())
                    .build();
        } catch (AppException ex) {
            throw ex;
        } catch (Exception ex) {
            log.warn("Gemini trả về JSON không hợp lệ cho campaign-draft: {}", ex.getMessage());
            throw new AppException(ErrorCode.AI_INVALID_RESPONSE);
        }
    }

    private String sanitizeAndTruncate(String input, int maxLength) {
        if (input == null) return "";
        String trimmed = input.trim();
        return trimmed.length() <= maxLength ? trimmed : trimmed.substring(0, maxLength);
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
