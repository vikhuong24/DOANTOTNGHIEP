package com.ndc.gayquy.dto.fundraiser;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Yêu cầu tạo mới hoặc cập nhật hồ sơ học sinh")
public class CreateOrUpdateStudentRequest {

    @NotBlank(message = "Họ và tên học sinh không được để trống")
    @Size(max = 100, message = "Họ và tên tối đa 100 ký tự")
    private String hoTen;

    @NotBlank(message = "Lớp học không được để trống")
    @Size(max = 20, message = "Tên lớp tối đa 20 ký tự")
    private String lop;

    private String gioiTinh;

    private LocalDate ngaySinh;

    @Size(max = 100, message = "Loại hỗ trợ tối đa 100 ký tự")
    private String loaiHoTro;

    private String moTa;

    private Long maPhuHuynh;
}
