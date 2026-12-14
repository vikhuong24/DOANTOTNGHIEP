package com.ndc.gayquy.dto.fundraiser;

import com.ndc.gayquy.common.enums.LoaiTaiLieu;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Thông tin tài liệu minh chứng")
public class FundraiserEvidenceResponse {

    @Schema(description = "Mã tài liệu minh chứng")
    private Long maMinhChung;

    @Schema(description = "Mã bài tài trợ liên quan")
    private Long maBaiTaiTro;

    @Schema(description = "Tiêu đề bài tài trợ")
    private String tieuDeBaiTaiTro;

    @Schema(description = "Mã đợt phân bổ liên quan")
    private Long maDotPhanBo;

    @Schema(description = "Tên đợt phân bổ")
    private String tenDotPhanBo;

    @Schema(description = "Loại tài liệu minh chứng")
    private LoaiTaiLieu loaiTaiLieu;

    @Schema(description = "Đường dẫn tải / xem tệp minh chứng")
    private String duongDanTep;

    @Schema(description = "Mô tả minh chứng")
    private String moTa;

    @Schema(description = "Thời gian tải lên")
    private LocalDateTime ngayTaiLen;

    @Schema(description = "Mã người đăng tải")
    private Long maNguoiDung;

    @Schema(description = "Tên người đăng tải")
    private String tenNguoiDung;
}
