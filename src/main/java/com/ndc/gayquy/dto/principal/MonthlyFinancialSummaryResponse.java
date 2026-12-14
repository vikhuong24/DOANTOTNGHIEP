package com.ndc.gayquy.dto.principal;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Thống kê tài chính chi tiết theo từng tháng")
public class MonthlyFinancialSummaryResponse {

    @Schema(description = "Năm")
    private Integer nam;

    @Schema(description = "Tháng")
    private Integer thang;

    @Schema(description = "Tháng/Năm hiển thị")
    private String thangNam;

    @Schema(description = "Tổng tiền quyên góp nhận được trong tháng (VNĐ)")
    private BigDecimal tongTienQuyenGop;

    @Schema(description = "Tổng tiền giải ngân trao hỗ trợ trong tháng (VNĐ)")
    private BigDecimal tongTienGiaiNgan;

    @Schema(description = "Chênh lệch thu - chi trong tháng (VNĐ)")
    private BigDecimal chenhLech;
}
