package com.ndc.gayquy.dto.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Số liệu thống kê bài đăng gây quỹ theo tháng")
public class MonthlyCampaignStatisticResponse {

    @Schema(description = "Năm")
    private Integer nam;

    @Schema(description = "Tháng")
    private Integer thang;

    @Schema(description = "Số lượng bài đăng")
    private Long soBaiDang;
}
