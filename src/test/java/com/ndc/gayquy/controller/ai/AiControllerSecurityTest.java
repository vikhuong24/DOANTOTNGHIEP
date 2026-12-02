package com.ndc.gayquy.controller.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ndc.gayquy.common.enums.CheDoSoanBai;
import com.ndc.gayquy.common.enums.TenVaiTro;
import com.ndc.gayquy.common.enums.TrangThaiNguoiDung;
import com.ndc.gayquy.config.SecurityConfig;
import com.ndc.gayquy.dto.ai.AiChatRequest;
import com.ndc.gayquy.dto.ai.AiChatResponse;
import com.ndc.gayquy.dto.ai.CampaignDraftRequest;
import com.ndc.gayquy.dto.ai.CampaignDraftResponse;
import com.ndc.gayquy.entity.NguoiDung;
import com.ndc.gayquy.entity.VaiTro;
import com.ndc.gayquy.security.CustomUserDetails;
import com.ndc.gayquy.security.CustomUserDetailsService;
import com.ndc.gayquy.security.JwtTokenProvider;
import com.ndc.gayquy.service.ai.AiOrchestratorService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.IntStream;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {AiChatController.class, AiCampaignController.class})
@Import(SecurityConfig.class)
class AiControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AiOrchestratorService aiOrchestratorService;

    @MockBean
    private JwtTokenProvider jwtTokenProvider;

    @MockBean
    private CustomUserDetailsService customUserDetailsService;

    private CustomUserDetails mockPrincipal(Long userId, TenVaiTro role) {
        VaiTro vaiTro = VaiTro.builder().maVaiTro(1L).tenVaiTro(role).build();
        NguoiDung nguoiDung = NguoiDung.builder()
                .maNguoiDung(userId)
                .hoTen("Test User")
                .tenDangNhap("user_" + role.name().toLowerCase())
                .email("user@test.com")
                .matKhau("encoded")
                .vaiTro(vaiTro)
                .trangThai(TrangThaiNguoiDung.HOATDONG)
                .build();
        return new CustomUserDetails(nguoiDung);
    }

    @Test
    void testGuestCannotAccessAiEndpoints() throws Exception {
        AiChatRequest chatReq = AiChatRequest.builder().tinNhan("Xin chào").build();

        mockMvc.perform(post("/ai/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(chatReq)))
                .andExpect(status().isUnauthorized());

        CampaignDraftRequest draftReq = CampaignDraftRequest.builder()
                .cheDo(CheDoSoanBai.GENERATE)
                .yeuCau("Viết bài kêu gọi test")
                .build();

        mockMvc.perform(post("/fundraiser/ai/campaign-draft")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(draftReq)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void testPrincipalAndAdminForbiddenFromAiEndpoints() throws Exception {
        AiChatRequest chatReq = AiChatRequest.builder().tinNhan("Xin chào").build();

        for (TenVaiTro deniedRole : List.of(TenVaiTro.HIEUTRUONG, TenVaiTro.ADMIN)) {
            CustomUserDetails principal = mockPrincipal(99L, deniedRole);
            mockMvc.perform(post("/ai/chat")
                            .with(SecurityMockMvcRequestPostProcessors.authentication(
                                    new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities())))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(chatReq)))
                    .andExpect(status().isForbidden());
        }

        CustomUserDetails adminPrincipal = mockPrincipal(1L, TenVaiTro.ADMIN);
        CampaignDraftRequest draftReq = CampaignDraftRequest.builder()
                .cheDo(CheDoSoanBai.GENERATE)
                .yeuCau("Viết bài kêu gọi test")
                .build();

        mockMvc.perform(post("/fundraiser/ai/campaign-draft")
                        .with(SecurityMockMvcRequestPostProcessors.authentication(
                                new UsernamePasswordAuthenticationToken(adminPrincipal, null, adminPrincipal.getAuthorities())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(draftReq)))
                .andExpect(status().isForbidden());
    }

    @Test
    void testAllowedRolesCanAccessChat() throws Exception {
        AiChatRequest chatReq = AiChatRequest.builder().tinNhan("Xin chào").build();
        when(aiOrchestratorService.chat(eq(10L), any(TenVaiTro.class), any(AiChatRequest.class)))
                .thenReturn(AiChatResponse.builder()
                        .traLoi("Xin chào bạn")
                        .thoiGian(LocalDateTime.now())
                        .goiYTiepTheo(List.of())
                        .build());

        for (TenVaiTro allowedRole : List.of(TenVaiTro.NHATAITRO, TenVaiTro.PHUHUYNH, TenVaiTro.CANBO)) {
            CustomUserDetails principal = mockPrincipal(10L, allowedRole);
            mockMvc.perform(post("/ai/chat")
                            .with(SecurityMockMvcRequestPostProcessors.authentication(
                                    new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities())))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(chatReq)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(1000))
                    .andExpect(jsonPath("$.result.traLoi").value("Xin chào bạn"));
        }
    }

    @Test
    void testOnlyCanBoCanAccessCampaignDraft() throws Exception {
        CampaignDraftRequest draftReq = CampaignDraftRequest.builder()
                .cheDo(CheDoSoanBai.GENERATE)
                .yeuCau("Viết bài kêu gọi ủng hộ học bổng")
                .build();

        when(aiOrchestratorService.draftCampaign(eq(3L), eq(TenVaiTro.CANBO), any(CampaignDraftRequest.class)))
                .thenReturn(CampaignDraftResponse.builder()
                        .tieuDeGoiY("Tiêu đề mẫu")
                        .noiDungGoiY("Nội dung mẫu")
                        .mucDoDayDu("DAY_DU")
                        .thongTinConThieu(List.of())
                        .build());

        CustomUserDetails canBo = mockPrincipal(3L, TenVaiTro.CANBO);
        mockMvc.perform(post("/fundraiser/ai/campaign-draft")
                        .with(SecurityMockMvcRequestPostProcessors.authentication(
                                new UsernamePasswordAuthenticationToken(canBo, null, canBo.getAuthorities())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(draftReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.tieuDeGoiY").value("Tiêu đề mẫu"));

        CustomUserDetails donor = mockPrincipal(4L, TenVaiTro.NHATAITRO);
        mockMvc.perform(post("/fundraiser/ai/campaign-draft")
                        .with(SecurityMockMvcRequestPostProcessors.authentication(
                                new UsernamePasswordAuthenticationToken(donor, null, donor.getAuthorities())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(draftReq)))
                .andExpect(status().isForbidden());
    }

    @Test
    void testChatValidationRejectsTooManyHistoryItems() throws Exception {
        List<AiChatRequest.ChatHistoryItem> sevenItems = IntStream.range(0, 7)
                .mapToObj(i -> AiChatRequest.ChatHistoryItem.builder()
                        .nguoiGui("USER")
                        .noiDung("Tin nhắn " + i)
                        .build())
                .toList();

        AiChatRequest invalidReq = AiChatRequest.builder()
                .tinNhan("Hỏi tiếp")
                .lichSuGanNhat(sevenItems)
                .build();

        CustomUserDetails donor = mockPrincipal(4L, TenVaiTro.NHATAITRO);
        mockMvc.perform(post("/ai/chat")
                        .with(SecurityMockMvcRequestPostProcessors.authentication(
                                new UsernamePasswordAuthenticationToken(donor, null, donor.getAuthorities())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidReq)))
                .andExpect(status().isBadRequest());
    }
}
