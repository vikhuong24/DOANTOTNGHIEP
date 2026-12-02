package com.ndc.gayquy.dto.ai;

import com.ndc.gayquy.common.enums.CheDoSoanBai;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Yêu cầu AI hỗ trợ soạn thảo nội dung bài đăng gây quỹ (chỉ dành cho CANBO)")
public class CampaignDraftRequest {

    @Schema(description = "Chế độ xử lý: GENERATE, REWRITE, EXPAND", example = "GENERATE")
    @NotNull(message = "Chế độ xử lý không được để trống")
    private CheDoSoanBai cheDo;

    @Schema(description = "Yêu cầu bằng ngôn ngữ tự nhiên của cán bộ", example = "Viết bài kêu gọi hỗ trợ 20 bộ sách chữ nổi Braille cho học sinh khiếm thị")
    @NotBlank(message = "Yêu cầu soạn thảo không được để trống")
    @Size(max = 2000, message = "Yêu cầu tối đa 2000 ký tự")
    private String yeuCau;

    @Schema(description = "Chủ đề bài đăng gây quỹ (không bắt buộc)")
    @Size(max = 255, message = "Chủ đề tối đa 255 ký tự")
    private String chuDe;

    @Schema(description = "Hoàn cảnh hoặc lý do gây quỹ (không bắt buộc)")
    @Size(max = 2000, message = "Hoàn cảnh tối đa 2000 ký tự")
    private String hoanCanh;

    @Schema(description = "Mục tiêu gây quỹ dự kiến (không bắt buộc)")
    @Size(max = 255, message = "Mục tiêu dự kiến tối đa 255 ký tự")
    private String mucTieuDuKien;

    @Schema(description = "Thời gian dự kiến vận động (không bắt buộc)")
    @Size(max = 255, message = "Thời gian dự kiến tối đa 255 ký tự")
    private String thoiGianDuKien;

    @Schema(description = "Nội dung bài đăng hiện tại (bắt buộc với REWRITE và EXPAND)")
    @Size(max = 10000, message = "Nội dung hiện tại tối đa 10000 ký tự")
    private String noiDungHienTai;

    @Schema(description = "Yêu cầu bổ sung của cán bộ (không bắt buộc)")
    @Size(max = 1000, message = "Yêu cầu bổ sung tối đa 1000 ký tự")
    private String yeuCauBoSung;
}
