package com.ndc.gayquy.dto.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Thống kê tổng thể về các bài đăng gây quỹ trong hệ thống")
public class CampaignStatisticResponse {

    @Schema(description = "Tổng số lượng bài đăng đã tạo")
    private Long tongSoBaiDang;

    @Schema(description = "Số bài đăng đang hoạt động / đang chạy (trạng thái DADUYET)")
    private Long soBaiDangChay;

    @Schema(description = "Số bài đăng đang chờ phê duyệt (trạng thái CHODUYET)")
    private Long soBaiChoDuyet;

    @Schema(description = "Số bài đăng đã hoàn thành / kết thúc (trạng thái KETTHUC)")
    private Long soBaiKetThuc;

    @Schema(description = "Số bài đăng lưu nháp (trạng thái NHAP)")
    private Long soBaiNhap;

    @Schema(description = "Số bài đăng bị từ chối (trạng thái TUCHOI)")
    private Long soBaiTuChoi;

    @Schema(description = "Biểu đồ thống kê số lượng bài đăng phân bổ theo tháng")
    private List<MonthlyCampaignStatisticResponse> thongKeTheoThang;
}
