package com.ndc.gayquy.controller.ai;

import com.ndc.gayquy.common.enums.TenVaiTro;
import com.ndc.gayquy.common.response.ApiResponse;
import com.ndc.gayquy.dto.ai.CampaignDraftRequest;
import com.ndc.gayquy.dto.ai.CampaignDraftResponse;
import com.ndc.gayquy.security.CustomUserDetails;
import com.ndc.gayquy.security.SecurityUtils;
import com.ndc.gayquy.service.ai.AiOrchestratorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/fundraiser/ai")
@RequiredArgsConstructor
@PreAuthorize("hasRole('CANBO')")
@Tag(name = "AI Assistant - Fundraiser", description = "API Trợ lý AI hỗ trợ soạn thảo nội dung bài đăng gây quỹ (chỉ dành cho CANBO)")
public class AiCampaignController {

    private final AiOrchestratorService aiOrchestratorService;

    @Operation(summary = "AI hỗ trợ soạn thảo / chỉnh sửa / kiểm tra bài đăng gây quỹ",
            description = "Chỉ trả về bản nháp để cán bộ xem xét; không tự động lưu, gửi duyệt hoặc xuất bản bài đăng.")
    @PostMapping("/campaign-draft")
    public ApiResponse<CampaignDraftResponse> draftCampaign(@Valid @RequestBody CampaignDraftRequest request) {
        CustomUserDetails userDetails = SecurityUtils.getCurrentUserDetails();
        TenVaiTro role = TenVaiTro.valueOf(userDetails.getVaiTro());
        CampaignDraftResponse response = aiOrchestratorService.draftCampaign(userDetails.getMaNguoiDung(), role, request);
        return ApiResponse.success(response);
    }
}
