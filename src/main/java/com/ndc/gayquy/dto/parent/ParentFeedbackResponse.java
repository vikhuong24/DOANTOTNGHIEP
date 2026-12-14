package com.ndc.gayquy.dto.parent;

import com.ndc.gayquy.common.enums.TrangThaiPhanHoi;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Thông tin phản hồi và câu trả lời dành cho phụ huynh")
public class ParentFeedbackResponse {

    @Schema(description = "Mã phản hồi")
    private Long maPhanHoi;

    @Schema(description = "Tiêu đề phản hồi")
    private String tieuDe;

    @Schema(description = "Nội dung phản hồi của phụ huynh")
    private String noiDung;

    @Schema(description = "Mã bài tài trợ liên quan")
    private Long maBaiTaiTro;

    @Schema(description = "Tiêu đề bài tài trợ liên quan")
    private String tieuDeBaiTaiTro;

    @Schema(description = "Mã đợt phân bổ liên quan")
    private Long maDotPhanBo;

    @Schema(description = "Tên đợt phân bổ liên quan")
    private String tenDotPhanBo;

    @Schema(description = "Nội dung câu trả lời từ nhà trường / cán bộ")
    private String noiDungTraLoi;

    @Schema(description = "Tên cán bộ trả lời phản hồi")
    private String tenCanBoTraLoi;

    @Schema(description = "Trạng thái xử lý phản hồi")
    private TrangThaiPhanHoi trangThai;

    @Schema(description = "Thời gian gửi phản hồi")
    private LocalDateTime ngayGui;

    @Schema(description = "Thời gian cán bộ trả lời phản hồi")
    private LocalDateTime ngayTraLoi;
}
