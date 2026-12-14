package com.ndc.gayquy.dto.parent;

import com.ndc.gayquy.common.enums.GioiTinh;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Thông tin học sinh con của phụ huynh")
public class StudentResponse {

    @Schema(description = "Mã học sinh")
    private Long maHocSinh;

    @Schema(description = "Họ và tên học sinh")
    private String hoTen;

    @Schema(description = "Ngày tháng năm sinh")
    private LocalDate ngaySinh;

    @Schema(description = "Giới tính")
    private GioiTinh gioiTinh;

    @Schema(description = "Lớp học hiện tại")
    private String lop;

    @Schema(description = "Loại hình hỗ trợ / Khuyết tật chuyên biệt")
    private String loaiHoTro;

    @Schema(description = "Mô tả / Hoàn cảnh học sinh")
    private String moTa;
}
