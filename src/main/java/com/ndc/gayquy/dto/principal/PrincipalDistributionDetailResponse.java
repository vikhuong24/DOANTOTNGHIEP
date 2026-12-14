package com.ndc.gayquy.dto.principal;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Chi tiết phân bổ cho từng học sinh")
public class PrincipalDistributionDetailResponse {

    @Schema(description = "Mã chi tiết phân bổ")
    private Long maChiTietPhanBo;

    @Schema(description = "Mã học sinh")
    private Long maHocSinh;

    @Schema(description = "Họ tên học sinh")
    private String tenHocSinh;

    @Schema(description = "Lớp học")
    private String lop;

    @Schema(description = "Số tiền phân bổ (VNĐ)")
    private BigDecimal soTien;

    @Schema(description = "Họ tên người nhận thay")
    private String nguoiNhan;

    @Schema(description = "Thời gian nhận")
    private LocalDateTime ngayNhan;

    @Schema(description = "Ghi chú phân bổ")
    private String ghiChu;
}
