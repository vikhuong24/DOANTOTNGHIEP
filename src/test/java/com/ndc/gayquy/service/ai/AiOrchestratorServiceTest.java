package com.ndc.gayquy.service.ai;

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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AiOrchestratorServiceTest {

    @Mock
    private AiContextBuilderService contextBuilderService;

    @Mock
    private LlmClientService llmClientService;

    private AiProperties aiProperties;
    private AiOrchestratorService orchestratorService;

    @BeforeEach
    void setUp() {
        aiProperties = new AiProperties();
        aiProperties.setRateLimitPerMinute(5);
        AiPromptBuilder promptBuilder = new AiPromptBuilder();
        orchestratorService = new AiOrchestratorService(
                contextBuilderService,
                promptBuilder,
                llmClientService,
                aiProperties,
                new ObjectMapper()
        );
    }

    @Test
    void testChatSuccessForDonor() {
        when(contextBuilderService.buildContext(TenVaiTro.NHATAITRO, 4L))
                .thenReturn("[LỊCH SỬ TÀI TRỢ] Tổng: 5.000.000 VNĐ");
        when(llmClientService.generateContent(anyString(), anyList(), eq(true)))
                .thenReturn("{\"traLoi\":\"Bạn đã đóng góp 5.000.000 VNĐ.\",\"goiYTiepTheo\":[\"Xem tiến độ\"]}");
        when(llmClientService.stripMarkdownJsonFence(anyString()))
                .thenAnswer(inv -> inv.getArgument(0));

        AiChatRequest request = AiChatRequest.builder()
                .tinNhan("Tôi đã đóng góp bao nhiêu?")
                .lichSuGanNhat(List.of(
                        AiChatRequest.ChatHistoryItem.builder().nguoiGui("USER").noiDung("Xin chào").build()
                ))
                .build();

        AiChatResponse response = orchestratorService.chat(4L, TenVaiTro.NHATAITRO, request);

        assertNotNull(response);
        assertEquals("Bạn đã đóng góp 5.000.000 VNĐ.", response.getTraLoi());
        assertEquals(List.of("Xem tiến độ"), response.getGoiYTiepTheo());
        assertNotNull(response.getThoiGian());
    }

    @Test
    void testChatForbiddenForPrincipalAndAdmin() {
        AiChatRequest request = AiChatRequest.builder().tinNhan("Xin chào").build();

        AppException exPrincipal = assertThrows(AppException.class,
                () -> orchestratorService.chat(2L, TenVaiTro.HIEUTRUONG, request));
        assertEquals(ErrorCode.UNAUTHORIZED, exPrincipal.getErrorCode());

        AppException exAdmin = assertThrows(AppException.class,
                () -> orchestratorService.chat(1L, TenVaiTro.ADMIN, request));
        assertEquals(ErrorCode.UNAUTHORIZED, exAdmin.getErrorCode());
    }

    @Test
    void testChatRateLimitExceeded() {
        when(contextBuilderService.buildContext(TenVaiTro.PHUHUYNH, 5L)).thenReturn("context");
        when(llmClientService.generateContent(anyString(), anyList(), eq(true)))
                .thenReturn("{\"traLoi\":\"OK\",\"goiYTiepTheo\":[]}");
        when(llmClientService.stripMarkdownJsonFence(anyString()))
                .thenAnswer(inv -> inv.getArgument(0));

        AiChatRequest request = AiChatRequest.builder().tinNhan("Con tôi nhận gì?").build();
        for (int i = 0; i < 5; i++) {
            orchestratorService.chat(5L, TenVaiTro.PHUHUYNH, request);
        }

        AppException rateLimited = assertThrows(AppException.class,
                () -> orchestratorService.chat(5L, TenVaiTro.PHUHUYNH, request));
        assertEquals(ErrorCode.AI_RATE_LIMITED, rateLimited.getErrorCode());
    }

    @Test
    void testDraftCampaignSuccessForCanBoAllModes() {
        String mockJson = """
                {
                  "tieuDeGoiY": "Chung tay hỗ trợ sách chữ nổi Braille",
                  "noiDungGoiY": "Nội dung nháp nhân văn...",
                  "mucTieuGoiY": "60.000.000 VNĐ",
                  "mucDoDayDu": "DAY_DU",
                  "thongTinConThieu": [],
                  "ghiChu": "Chỉ là bản nháp"
                }
                """;
        when(llmClientService.generateContent(anyString(), anyList(), eq(true))).thenReturn(mockJson);
        when(llmClientService.stripMarkdownJsonFence(anyString())).thenAnswer(inv -> inv.getArgument(0));

        // GENERATE chỉ cần cheDo + yeuCau
        CampaignDraftRequest generateReq = CampaignDraftRequest.builder()
                .cheDo(CheDoSoanBai.GENERATE)
                .yeuCau("Viết bài kêu gọi tài trợ 20 bộ sách chữ nổi Braille")
                .build();
        CampaignDraftResponse generateRes = orchestratorService.draftCampaign(3L, TenVaiTro.CANBO, generateReq);
        assertEquals("Chung tay hỗ trợ sách chữ nổi Braille", generateRes.getTieuDeGoiY());

        // REWRITE & EXPAND với noiDungHienTai + yeuCau
        for (CheDoSoanBai mode : List.of(CheDoSoanBai.REWRITE, CheDoSoanBai.EXPAND)) {
            CampaignDraftRequest req = CampaignDraftRequest.builder()
                    .cheDo(mode)
                    .yeuCau("Cải thiện nội dung cho rõ ràng và nhân văn hơn")
                    .noiDungHienTai("Nội dung mẫu hiện tại")
                    .build();
            CampaignDraftResponse res = orchestratorService.draftCampaign(3L, TenVaiTro.CANBO, req);
            assertEquals("Chung tay hỗ trợ sách chữ nổi Braille", res.getTieuDeGoiY());
            assertEquals("DAY_DU", res.getMucDoDayDu());
        }
    }

    @Test
    void testDraftCampaignValidationAndRoleCheck() {
        CampaignDraftRequest missingYeuCau = CampaignDraftRequest.builder()
                .cheDo(CheDoSoanBai.GENERATE)
                .build();
        AppException invalidEx = assertThrows(AppException.class,
                () -> orchestratorService.draftCampaign(3L, TenVaiTro.CANBO, missingYeuCau));
        assertEquals(ErrorCode.INVALID_KEY, invalidEx.getErrorCode());

        CampaignDraftRequest emptyRewrite = CampaignDraftRequest.builder()
                .cheDo(CheDoSoanBai.REWRITE)
                .yeuCau("Viết lại cho trang trọng hơn")
                .build();
        AppException rewriteEx = assertThrows(AppException.class,
                () -> orchestratorService.draftCampaign(3L, TenVaiTro.CANBO, emptyRewrite));
        assertEquals(ErrorCode.INVALID_KEY, rewriteEx.getErrorCode());

        CampaignDraftRequest emptyExpand = CampaignDraftRequest.builder()
                .cheDo(CheDoSoanBai.EXPAND)
                .yeuCau("Mở rộng thêm phần hoàn cảnh")
                .build();
        AppException expandEx = assertThrows(AppException.class,
                () -> orchestratorService.draftCampaign(3L, TenVaiTro.CANBO, emptyExpand));
        assertEquals(ErrorCode.INVALID_KEY, expandEx.getErrorCode());

        CampaignDraftRequest validReq = CampaignDraftRequest.builder()
                .cheDo(CheDoSoanBai.GENERATE)
                .yeuCau("Viết bài kêu gọi hỗ trợ học bổng")
                .build();
        AppException donorEx = assertThrows(AppException.class,
                () -> orchestratorService.draftCampaign(4L, TenVaiTro.NHATAITRO, validReq));
        assertEquals(ErrorCode.UNAUTHORIZED, donorEx.getErrorCode());
    }

    @Test
    void testDraftCampaignInvalidJsonFromLlmThrowsError() {
        when(llmClientService.generateContent(anyString(), anyList(), eq(true))).thenReturn("not-json");
        when(llmClientService.stripMarkdownJsonFence(anyString())).thenReturn("not-json");

        CampaignDraftRequest req = CampaignDraftRequest.builder()
                .cheDo(CheDoSoanBai.GENERATE)
                .yeuCau("Viết bài kêu gọi hỗ trợ học bổng")
                .build();

        AppException ex = assertThrows(AppException.class,
                () -> orchestratorService.draftCampaign(3L, TenVaiTro.CANBO, req));
        assertEquals(ErrorCode.AI_INVALID_RESPONSE, ex.getErrorCode());
    }
}
