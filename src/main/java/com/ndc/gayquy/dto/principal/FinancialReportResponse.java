package com.ndc.gayquy.dto.principal;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Báo cáo tổng hợp tài chính gây quỹ và giải ngân")
public class FinancialReportResponse {

    @Schema(description = "Tổng tiền đã nhận quyên góp (VNĐ)")
    private BigDecimal tongTienQuyenGop;

    @Schema(description = "Tổng tiền đã giải ngân trao hỗ trợ (VNĐ)")
    private BigDecimal tongTienGiaiNgan;

    @Schema(description = "Số dư quỹ hiện tại (VNĐ)")
    private BigDecimal soDuQuyHienTai;

    @Schema(description = "Tổng số lượt đóng góp thành công")
    private Long tongSoLuotQuyenGop;

    @Schema(description = "Tổng số học sinh đã nhận hỗ trợ")
    private Long tongSoHocSinhNhanHoTro;

    @Schema(description = "Danh sách thống kê tài chính theo từng tháng (GROUP BY)")
    private List<MonthlyFinancialSummaryResponse> thongKeTheoThang;

    public BigDecimal getChiChuaXacDinhKy() {
        if (tongTienGiaiNgan == null || thongKeTheoThang == null) return null;
        return tongTienGiaiNgan.subtract(thongKeTheoThang.stream()
                .map(MonthlyFinancialSummaryResponse::getTongTienGiaiNgan)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
    }
}
