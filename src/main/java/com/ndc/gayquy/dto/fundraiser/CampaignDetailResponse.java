package com.ndc.gayquy.dto.fundraiser;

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
@Schema(description = "Thông tin chi tiết bài đăng gây quỹ")
public class CampaignDetailResponse {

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

    @Schema(description = "Lý do từ chối (nếu bị Hiệu trưởng từ chối)")
    private String lyDoTuChoi;

    @Schema(description = "Mã cán bộ phụ trách")
    private Long maCanBo;

    @Schema(description = "Tên cán bộ phụ trách")
    private String tenCanBo;

    @Schema(description = "Thời gian bắt đầu")
    private LocalDateTime ngayBatDau;

    @Schema(description = "Thời gian kết thúc")
    private LocalDateTime ngayKetThuc;
}
