package com.ndc.gayquy.service.fundraiser;

import com.ndc.gayquy.common.enums.GioiTinh;
import com.ndc.gayquy.common.exception.AppException;
import com.ndc.gayquy.common.exception.ErrorCode;
import com.ndc.gayquy.dto.fundraiser.FundraiserStudentResponse;
import com.ndc.gayquy.entity.HocSinh;
import com.ndc.gayquy.entity.NguoiDung;
import com.ndc.gayquy.repository.HocSinhRepository;
import com.ndc.gayquy.repository.NguoiDungRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service("fundraiserStudentService")
@RequiredArgsConstructor
public class StudentService {

    private final HocSinhRepository hocSinhRepository;
    private final NguoiDungRepository nguoiDungRepository;

    @Transactional(readOnly = true)
    public List<FundraiserStudentResponse> getAllStudents(String keyword) {
        String search = (keyword != null && !keyword.isBlank()) ? keyword.trim() : null;
        List<HocSinh> list = hocSinhRepository.searchStudents(search);

        return list.stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public FundraiserStudentResponse getStudentById(Long id) {
        HocSinh h = hocSinhRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.HOC_SINH_NOT_FOUND));
        return mapToResponse(h);
    }

    @Transactional
    public Map<String, Integer> importStudents(List<Map<String, Object>> rows) {
        int insertedCount = 0;
        int updatedCount = 0;
        if (rows == null || rows.isEmpty()) {
            return Map.of("insertedCount", 0, "updatedCount", 0);
        }

        for (Map<String, Object> row : rows) {
            String hoTen = getStr(row, "hoten", "hoTen");
            if (hoTen == null || hoTen.isBlank()) continue;

            Long maHocSinh = getLong(row, "mahocsinh", "maHocSinh");
            HocSinh hs = (maHocSinh != null)
                    ? hocSinhRepository.findById(maHocSinh).orElse(new HocSinh())
                    : new HocSinh();
            boolean isNew = (hs.getMaHocSinh() == null);

            hs.setHoTen(hoTen.trim());
            hs.setLop(getStr(row, "lop"));
            hs.setGioiTinh(parseGioiTinh(getStr(row, "gioitinh", "gioiTinh")));

            String ngaySinhStr = getStr(row, "ngaysinh", "ngaySinh");
            if (ngaySinhStr != null && !ngaySinhStr.isBlank()) {
                try {
                    hs.setNgaySinh(LocalDate.parse(ngaySinhStr.trim().substring(0, 10)));
                } catch (Exception ignored) {
                }
            }

            String hoanCanh = getStr(row, "hoancanh", "loaiHoTro", "moTa");
            if (hoanCanh != null) {
                String trimmed = hoanCanh.trim();
                hs.setLoaiHoTro(trimmed.length() > 100 ? trimmed.substring(0, 100) : trimmed);
                hs.setMoTa(trimmed);
            }

            Long maPhuHuynh = getLong(row, "mahuuhuynh", "maPhuHuynh", "maphuhuynh");
            if (maPhuHuynh != null) {
                nguoiDungRepository.findById(maPhuHuynh).ifPresent(hs::setPhuHuynh);
            }

            hocSinhRepository.save(hs);
            if (isNew) insertedCount++;
            else updatedCount++;
        }

        return Map.of("insertedCount", insertedCount, "updatedCount", updatedCount);
    }

    private String getStr(Map<String, Object> row, String... keys) {
        for (String key : keys) {
            Object val = row.get(key);
            if (val != null && !String.valueOf(val).trim().isEmpty()) {
                return String.valueOf(val).trim();
            }
        }
        return null;
    }

    private Long getLong(Map<String, Object> row, String... keys) {
        String s = getStr(row, keys);
        if (s == null) return null;
        try {
            return Long.parseLong(s.replaceAll("\\.0+$", ""));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private GioiTinh parseGioiTinh(String raw) {
        if (raw == null) return GioiTinh.NAM;
        String upper = raw.trim().toUpperCase();
        if (upper.equals("NU") || upper.equals("NỮ") || upper.equals("FEMALE") || upper.equals("F")) {
            return GioiTinh.NU;
        }
        if (upper.equals("KHAC") || upper.equals("KHÁC")) {
            return GioiTinh.KHAC;
        }
        return GioiTinh.NAM;
    }

    private FundraiserStudentResponse mapToResponse(HocSinh h) {
        NguoiDung ph = h.getPhuHuynh();
        return FundraiserStudentResponse.builder()
                .maHocSinh(h.getMaHocSinh())
                .hoTen(h.getHoTen())
                .ngaySinh(h.getNgaySinh())
                .gioiTinh(h.getGioiTinh())
                .lop(h.getLop())
                .loaiHoTro(h.getLoaiHoTro())
                .moTa(h.getMoTa())
                .maPhuHuynh(ph != null ? ph.getMaNguoiDung() : null)
                .tenPhuHuynh(ph != null ? ph.getHoTen() : null)
                .sdtPhuHuynh(ph != null ? ph.getSdt() : null)
                .build();
    }
}
