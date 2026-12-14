package com.ndc.gayquy.dto.principal;

import com.ndc.gayquy.common.enums.TrangThaiPhanHoi;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Thông tin phản hồi người dùng dành cho Hiệu trưởng giám sát")
public class PrincipalFeedbackResponse {

    @Schema(description = "Mã phản hồi")
    private Long maPhanHoi;

    @Schema(description = "Mã người gửi phản hồi")
    private Long maNguoiGui;

    @Schema(description = "Họ tên người gửi")
    private String tenNguoiGui;

    @Schema(description = "Email người gửi")
    private String emailNguoiGui;

    @Schema(description = "Số điện thoại người gửi")
    private String sdtNguoiGui;

    @Schema(description = "Vai trò người gửi")
    private String vaiTroNguoiGui;

    @Schema(description = "Mã bài tài trợ liên quan")
    private Long maBaiTaiTro;

    @Schema(description = "Tiêu đề bài tài trợ")
    private String tieuDeBaiTaiTro;

    @Schema(description = "Mã đợt phân bổ liên quan")
    private Long maDotPhanBo;

    @Schema(description = "Tên đợt phân bổ")
    private String tenDotPhanBo;

    @Schema(description = "Tiêu đề phản hồi")
    private String tieuDe;

    @Schema(description = "Nội dung phản hồi / thắc mắc")
    private String noiDung;

    @Schema(description = "Nội dung câu trả lời của cán bộ")
    private String noiDungTraLoi;

    @Schema(description = "Mã cán bộ đã trả lời")
    private Long maCanBo;

    @Schema(description = "Tên cán bộ đã trả lời")
    private String tenCanBo;

    @Schema(description = "Trạng thái xử lý phản hồi")
    private TrangThaiPhanHoi trangThai;

    @Schema(description = "Thời gian gửi phản hồi")
    private LocalDateTime ngayGui;

    @Schema(description = "Thời gian cán bộ trả lời")
    private LocalDateTime ngayTraLoi;
}
