package com.ndc.gayquy.dto.fundraiser;

import com.ndc.gayquy.common.enums.GioiTinh;
import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FundraiserStudentResponse {

    private Long maHocSinh;
    private String hoTen;
    private LocalDate ngaySinh;
    private GioiTinh gioiTinh;
    private String lop;
    private String loaiHoTro;
    private String moTa;
    private Long maPhuHuynh;
    private String tenPhuHuynh;
    private String sdtPhuHuynh;
}
