package com.ndc.gayquy.dto.fundraiser;

import com.fasterxml.jackson.annotation.JsonAlias;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Dòng dữ liệu import học sinh từ Excel")
public class ImportStudentRowRequest {

    @JsonAlias({"mahocsinh", "maHocSinh"})
    private Long maHocSinh;

    @JsonAlias({"maphuhuynh", "maPhuHuynh", "mahuuhuynh"})
    private Long maPhuHuynh;

    @NotBlank(message = "Họ và tên học sinh không được để trống")
    @Size(max = 100, message = "Họ và tên tối đa 100 ký tự")
    @JsonAlias({"hoten", "hoTen"})
    private String hoTen;

    @JsonAlias({"ngaysinh", "ngaySinh"})
    private String ngaySinh;

    @JsonAlias({"gioitinh", "gioiTinh"})
    private String gioiTinh;

    @NotBlank(message = "Lớp học không được để trống")
    @Size(max = 20, message = "Tên lớp tối đa 20 ký tự")
    private String lop;

    @JsonAlias({"loaihotro", "loaiHoTro", "hoancanh", "hoanCanh"})
    private String loaiHoTro;

    @JsonAlias({"mota", "moTa"})
    private String moTa;
}
