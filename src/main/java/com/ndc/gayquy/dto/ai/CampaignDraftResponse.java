package com.ndc.gayquy.dto.ai;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Bản nháp bài đăng gây quỹ do AI đề xuất")
public class CampaignDraftResponse {

    @Schema(description = "Tiêu đề đề xuất")
    private String tieuDeGoiY;

    @Schema(description = "Nội dung bài đăng đề xuất")
    private String noiDungGoiY;

    @Schema(description = "Gợi ý về mục tiêu gây quỹ")
    private String mucTieuGoiY;

    @Schema(description = "Đánh giá mức độ đầy đủ (DAY_DU, THIEU_THONG_TIN, CAN_BO_SUNG)")
    private String mucDoDayDu;

    @Schema(description = "Danh sách những thông tin còn thiếu")
    private List<String> thongTinConThieu;

    @Schema(description = "Lưu ý hoặc đề xuất bổ sung")
    private String ghiChu;
}
