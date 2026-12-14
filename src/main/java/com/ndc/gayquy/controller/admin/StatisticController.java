package com.ndc.gayquy.controller.admin;

import com.ndc.gayquy.common.response.ApiResponse;
import com.ndc.gayquy.dto.admin.CampaignStatisticResponse;
import com.ndc.gayquy.service.admin.StatisticService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/statistics")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin", description = "Các API dành cho Quản trị viên hệ thống")
public class StatisticController {

    private final StatisticService statisticService;

    @Operation(summary = "Thống kê bài đăng gây quỹ",
            description = "Trả về tổng số bài đăng, số bài đang chạy (DADUYET), thống kê theo các trạng thái và số liệu bài đăng phân bổ theo từng tháng.")
    @GetMapping("/campaigns")
    public ApiResponse<CampaignStatisticResponse> getCampaignStatistics() {
        CampaignStatisticResponse response = statisticService.getCampaignStatistics();
        return ApiResponse.success(response);
    }
}
