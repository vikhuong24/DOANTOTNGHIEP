package com.ndc.gayquy.service.fundraiser;

import com.ndc.gayquy.common.enums.GioiTinh;
import com.ndc.gayquy.common.enums.TenVaiTro;
import com.ndc.gayquy.common.exception.AppException;
import com.ndc.gayquy.common.exception.ErrorCode;
import com.ndc.gayquy.dto.fundraiser.CreateOrUpdateStudentRequest;
import com.ndc.gayquy.dto.fundraiser.FundraiserStudentResponse;
import com.ndc.gayquy.dto.fundraiser.ImportStudentRowRequest;
import com.ndc.gayquy.entity.HocSinh;
import com.ndc.gayquy.entity.NguoiDung;
import com.ndc.gayquy.repository.CTPhanBoRepository;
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
    private final CTPhanBoRepository ctPhanBoRepository;

    @Transactional(readOnly = true)
    public List<FundraiserStudentResponse> getAllStudents(String keyword) {
        return getAllStudents(keyword, null);
    }

    @Transactional(readOnly = true)
    public List<FundraiserStudentResponse> getAllStudents(String keyword, String lop) {
        String search = (keyword != null && !keyword.isBlank()) ? keyword.trim() : null;
        String lopFilter = (lop != null && !lop.isBlank()) ? lop.trim() : null;
        List<HocSinh> list = hocSinhRepository.searchStudents(search, lopFilter);

        return list.stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public FundraiserStudentResponse getStudentById(Long id) {
        HocSinh h = hocSinhRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.HOC_SINH_NOT_FOUND));
        return mapToResponse(h);
    }

    @Transactional
    public FundraiserStudentResponse createStudent(CreateOrUpdateStudentRequest request) {
        HocSinh hs = new HocSinh();
        applyStudentFields(hs, request.getHoTen(), request.getLop(), request.getGioiTinh(),
                request.getNgaySinh(), request.getLoaiHoTro(), request.getMoTa(), request.getMaPhuHuynh());
        HocSinh saved = hocSinhRepository.save(hs);
        log.info("Đã thêm mới học sinh #{} ({})", saved.getMaHocSinh(), saved.getHoTen());
        return mapToResponse(saved);
    }

    @Transactional
    public FundraiserStudentResponse updateStudent(Long id, CreateOrUpdateStudentRequest request) {
        HocSinh hs = hocSinhRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.HOC_SINH_NOT_FOUND));
        applyStudentFields(hs, request.getHoTen(), request.getLop(), request.getGioiTinh(),
                request.getNgaySinh(), request.getLoaiHoTro(), request.getMoTa(), request.getMaPhuHuynh());
        HocSinh saved = hocSinhRepository.save(hs);
        log.info("Đã cập nhật hồ sơ học sinh #{}", saved.getMaHocSinh());
        return mapToResponse(saved);
    }

    @Transactional
    public void deleteStudent(Long id) {
        HocSinh hs = hocSinhRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.HOC_SINH_NOT_FOUND));
        if (!ctPhanBoRepository.findByHocSinh_MaHocSinh(id).isEmpty()) {
            throw new AppException(ErrorCode.INVALID_KEY,
                    "Không thể xóa học sinh đã có lịch sử nhận phân bổ hỗ trợ!");
        }
        hocSinhRepository.delete(hs);
        log.info("Đã xóa hồ sơ học sinh #{}", id);
    }

    @Transactional
    public Map<String, Integer> importStudents(List<ImportStudentRowRequest> rows) {
        int insertedCount = 0;
        int updatedCount = 0;
        if (rows == null || rows.isEmpty()) {
            return Map.of("insertedCount", 0, "updatedCount", 0);
        }

        for (ImportStudentRowRequest row : rows) {
            HocSinh hs = (row.getMaHocSinh() != null)
                    ? hocSinhRepository.findById(row.getMaHocSinh()).orElse(new HocSinh())
                    : new HocSinh();
            boolean isNew = (hs.getMaHocSinh() == null);

            LocalDate ngaySinh = null;
            if (row.getNgaySinh() != null && !row.getNgaySinh().isBlank()) {
                try {
                    String rawDate = row.getNgaySinh().trim();
                    ngaySinh = LocalDate.parse(rawDate.length() >= 10 ? rawDate.substring(0, 10) : rawDate);
                } catch (Exception ex) {
                    throw new AppException(ErrorCode.INVALID_KEY,
                            "Ngày sinh không hợp lệ ở học sinh '" + row.getHoTen() + "' (định dạng YYYY-MM-DD)");
                }
            }

            String moTaVal = (row.getMoTa() != null && !row.getMoTa().isBlank()) ? row.getMoTa().trim() : row.getLoaiHoTro();
            applyStudentFields(hs, row.getHoTen(), row.getLop(), row.getGioiTinh(),
                    ngaySinh, row.getLoaiHoTro(), moTaVal, row.getMaPhuHuynh());

            hocSinhRepository.save(hs);
            if (isNew) insertedCount++;
            else updatedCount++;
        }

        return Map.of("insertedCount", insertedCount, "updatedCount", updatedCount);
    }

    private void applyStudentFields(
            HocSinh hs,
            String hoTen,
            String lop,
            String gioiTinh,
            LocalDate ngaySinh,
            String loaiHoTro,
            String moTa,
            Long maPhuHuynh
    ) {
        hs.setHoTen(hoTen.trim());
        hs.setLop(lop.trim());
        hs.setGioiTinh(parseGioiTinh(gioiTinh));
        hs.setNgaySinh(ngaySinh);

        if (loaiHoTro != null && !loaiHoTro.isBlank()) {
            String trimmed = loaiHoTro.trim();
            hs.setLoaiHoTro(trimmed.length() > 100 ? trimmed.substring(0, 100) : trimmed);
        } else {
            hs.setLoaiHoTro(null);
        }

        hs.setMoTa(moTa != null && !moTa.isBlank() ? moTa.trim() : null);

        if (maPhuHuynh != null && maPhuHuynh > 0) {
            NguoiDung parent = nguoiDungRepository.findById(maPhuHuynh)
                    .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED,
                            "Không tìm thấy phụ huynh với mã #" + maPhuHuynh));
            if (parent.getVaiTro() == null || parent.getVaiTro().getTenVaiTro() != TenVaiTro.PHUHUYNH) {
                throw new AppException(ErrorCode.INVALID_KEY,
                        "Người dùng #" + maPhuHuynh + " không có vai trò PHUHUYNH!");
            }
            hs.setPhuHuynh(parent);
        } else {
            hs.setPhuHuynh(null);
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
