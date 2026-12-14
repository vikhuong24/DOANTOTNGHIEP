package com.ndc.gayquy.dto.parent;

import com.ndc.gayquy.common.enums.LoaiTaiLieu;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Minh chứng trao tặng cho học sinh")
public class StudentEvidenceResponse {

    @Schema(description = "Mã tài liệu minh chứng")
    private Long maMinhChung;

    @Schema(description = "Mã đợt phân bổ")
    private Long maDotPhanBo;

    @Schema(description = "Tên đợt phân bổ trao tặng")
    private String tenDotPhanBo;

    @Schema(description = "Mã bài tài trợ liên quan")
    private Long maBaiTaiTro;

    @Schema(description = "Tiêu đề bài tài trợ liên quan")
    private String tieuDeBaiTaiTro;

    @Schema(description = "Loại tài liệu minh chứng")
    private LoaiTaiLieu loaiTaiLieu;

    @Schema(description = "Đường dẫn tải / xem tệp minh chứng")
    private String duongDanTep;

    @Schema(description = "Mô tả minh chứng")
    private String moTa;

    @Schema(description = "Thời gian tải lên minh chứng")
    private LocalDateTime ngayTaiLen;

    @Schema(description = "Họ tên người đăng tải minh chứng")
    private String nguoiDang;
}
