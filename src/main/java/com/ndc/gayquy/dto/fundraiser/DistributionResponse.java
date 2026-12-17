package com.ndc.gayquy.dto.fundraiser;

import com.ndc.gayquy.common.enums.TrangThaiDotPhanBo;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Thông tin đợt phân bổ kinh phí")
public class DistributionResponse {

    @Schema(description = "Mã đợt phân bổ")
    private Long maDotPhanBo;

    @Schema(description = "Mã bài tài trợ liên quan")
    private Long maBaiTaiTro;

    @Schema(description = "Tiêu đề bài tài trợ")
    private String tieuDeBaiTaiTro;

    @Schema(description = "Tên đợt phân bổ")
    private String tenDot;

    @Schema(description = "Tổng tiền đợt phân bổ (VNĐ)")
    private BigDecimal tongTien;

    @Schema(description = "Thời gian tổ chức trao")
    private LocalDateTime ngayTrao;

    @Schema(description = "Trạng thái đợt phân bổ")
    private TrangThaiDotPhanBo trangThai;

    @Schema(description = "Lý do từ chối (nếu bị Hiệu trưởng từ chối)")
    private String lyDoTuChoi;

    @Schema(description = "Mã cán bộ lập đợt phân bổ")
    private Long maCanBo;

    @Schema(description = "Tên cán bộ lập đợt phân bổ")
    private String tenCanBo;

    @Schema(description = "Mã hiệu trưởng phê duyệt (nếu đã duyệt)")
    private Long maHieuTruong;

    @Schema(description = "Tên hiệu trưởng phê duyệt")
    private String tenHieuTruong;

    @Schema(description = "Danh sách chi tiết phân bổ cho từng học sinh")
    private List<DistributionDetailResponse> chiTietPhanBo;
}
