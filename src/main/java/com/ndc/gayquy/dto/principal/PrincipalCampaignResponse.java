package com.ndc.gayquy.dto.principal;

import com.ndc.gayquy.common.enums.TrangThaiBaiDang;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Thông tin bài đăng gây quỹ dành cho Hiệu trưởng xét duyệt")
public class PrincipalCampaignResponse {

    @Schema(description = "Mã bài tài trợ")
    private Long maBaiTaiTro;

    @Schema(description = "Tiêu đề bài đăng")
    private String tieuDe;

    @Schema(description = "Nội dung bài viết")
    private String noiDung;

    @Schema(description = "Đường dẫn ảnh bìa")
    private String anhBia;

    @Schema(description = "Mục tiêu kêu gọi (VNĐ)")
    private BigDecimal mucTieu;

    @Schema(description = "Tổng tiền đã nhận thực tế (VNĐ)")
    private BigDecimal tongTienDaNhan;

    @Schema(description = "Trạng thái bài đăng")
    private TrangThaiBaiDang trangThai;

    @Schema(description = "Lý do từ chối (nếu có)")
    private String lyDoTuChoi;

    @Schema(description = "Mã cán bộ lập bài đăng")
    private Long maCanBo;

    @Schema(description = "Tên cán bộ lập bài đăng")
    private String tenCanBo;

    @Schema(description = "Mã hiệu trưởng phê duyệt")
    private Long maHieuTruong;

    @Schema(description = "Tên hiệu trưởng phê duyệt")
    private String tenHieuTruong;

    @Schema(description = "Thời gian bắt đầu")
    private LocalDateTime ngayBatDau;

    @Schema(description = "Thời gian kết thúc")
    private LocalDateTime ngayKetThuc;
}
