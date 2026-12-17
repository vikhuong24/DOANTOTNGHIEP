package com.ndc.gayquy.service;

import com.ndc.gayquy.common.enums.TenVaiTro;
import com.ndc.gayquy.common.enums.TrangThaiPhanHoi;
import com.ndc.gayquy.common.enums.TrangThaiTaiTro;
import com.ndc.gayquy.common.exception.AppException;
import com.ndc.gayquy.common.exception.ErrorCode;
import com.ndc.gayquy.dto.fundraiser.*;
import com.ndc.gayquy.dto.guest.PageCustomResponse;
import com.ndc.gayquy.dto.guest.StatementResponse;
import com.ndc.gayquy.entity.*;
import com.ndc.gayquy.repository.*;
import com.ndc.gayquy.service.fundraiser.ApprovalService;
import com.ndc.gayquy.service.fundraiser.FeedbackService;
import com.ndc.gayquy.service.fundraiser.StudentService;
import com.ndc.gayquy.service.guest.StatementService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class Phase3SyncAndDataTest {

    @Mock private TaiTroRepository taiTroRepository;
    @Mock private DeXuatTaiTroRepository deXuatTaiTroRepository;
    @Mock private TTTaiTroRepository ttTaiTroRepository;
    @Mock private NguoiDungRepository nguoiDungRepository;
    @Mock private HocSinhRepository hocSinhRepository;
    @Mock private CTPhanBoRepository ctPhanBoRepository;
    @Mock private PhanHoiRepository phanHoiRepository;

    @InjectMocks private ApprovalService approvalService;
    @InjectMocks private StudentService studentService;
    @InjectMocks private StatementService statementService;
    @InjectMocks private FeedbackService feedbackService;

    @Test
    void testGetPendingDonationsByDaDuyetStatus() {
        TaiTro approved = TaiTro.builder()
                .maTaiTro(12L)
                .trangThai(TrangThaiTaiTro.DADUYET)
                .soTienDk(BigDecimal.valueOf(1_000_000))
                .build();
        when(taiTroRepository.findByTrangThaiInOrderByNgayGuiDesc(List.of(TrangThaiTaiTro.DADUYET)))
                .thenReturn(List.of(approved));

        List<PendingDonationResponse> res = approvalService.getPendingDonations(TrangThaiTaiTro.DADUYET);
        assertEquals(1, res.size());
        assertEquals(12L, res.get(0).getMaTaiTro());
        assertEquals(TrangThaiTaiTro.DADUYET, res.get(0).getTrangThai());
    }

    @Test
    void testCreateUpdateSearchAndImportStudentWithParentLink() {
        VaiTro parentRole = VaiTro.builder().maVaiTro(5L).tenVaiTro(TenVaiTro.PHUHUYNH).build();
        NguoiDung parent = NguoiDung.builder().maNguoiDung(5L).hoTen("Phụ huynh A").vaiTro(parentRole).build();
        when(nguoiDungRepository.findById(5L)).thenReturn(Optional.of(parent));
        when(hocSinhRepository.save(any(HocSinh.class))).thenAnswer(i -> {
            HocSinh h = i.getArgument(0);
            if (h.getMaHocSinh() == null) h.setMaHocSinh(101L);
            return h;
        });

        CreateOrUpdateStudentRequest req = CreateOrUpdateStudentRequest.builder()
                .hoTen("Em Minh")
                .lop("3A")
                .gioiTinh("NAM")
                .maPhuHuynh(5L)
                .build();

        FundraiserStudentResponse created = studentService.createStudent(req);
        assertEquals(101L, created.getMaHocSinh());
        assertEquals(5L, created.getMaPhuHuynh());

        when(hocSinhRepository.searchStudents("Minh", "3A")).thenReturn(List.of(
                HocSinh.builder().maHocSinh(101L).hoTen("Em Minh").lop("3A").phuHuynh(parent).build()
        ));
        List<FundraiserStudentResponse> found = studentService.getAllStudents("Minh", "3A");
        assertEquals(1, found.size());
        assertEquals("3A", found.get(0).getLop());

        ImportStudentRowRequest importRow = ImportStudentRowRequest.builder()
                .hoTen("Em Lan")
                .lop("2B")
                .ngaySinh("2016-04-10")
                .maPhuHuynh(5L)
                .build();
        Map<String, Integer> importRes = studentService.importStudents(List.of(importRow));
        assertEquals(1, importRes.get("insertedCount"));
    }

    @Test
    void testStatementFiltersByDateAndComputesFullTotalAmount() {
        LocalDate from = LocalDate.of(2026, 12, 1);
        LocalDate to = LocalDate.of(2026, 12, 14);
        TaiTro row = TaiTro.builder()
                .maTaiTro(1L)
                .soTienTt(BigDecimal.valueOf(500_000))
                .ngayNhan(LocalDateTime.of(2026, 12, 10, 10, 0))
                .trangThai(TrangThaiTaiTro.DANHAN)
                .build();

        when(taiTroRepository.findPublicStatements(
                eq(List.of(TrangThaiTaiTro.DANHAN)), isNull(), any(), any(), eq(PageRequest.of(0, 1))))
                .thenReturn(new PageImpl<>(List.of(row), PageRequest.of(0, 1), 3));
        when(taiTroRepository.sumPublicStatementsAmount(
                eq(List.of(TrangThaiTaiTro.DANHAN)), isNull(), any(), any()))
                .thenReturn(BigDecimal.valueOf(2_500_000)); // Tổng toàn bộ 3 bản ghi > 500k của trang 1

        PageCustomResponse<StatementResponse> page = statementService.layDanhSachSaoKe(null, from, to, 0, 1);
        assertEquals(1, page.getItems().size());
        assertEquals(3, page.getTotalElements());
        assertEquals(BigDecimal.valueOf(2_500_000), page.getTotalAmount());
    }

    @Test
    void testFeedbackFilteredByRoleReturnsExactSenderRole() {
        VaiTro phRole = VaiTro.builder().tenVaiTro(TenVaiTro.PHUHUYNH).build();
        NguoiDung parent = NguoiDung.builder().maNguoiDung(5L).hoTen("Phụ huynh").vaiTro(phRole).build();
        PhanHoi fb = PhanHoi.builder()
                .maPhanHoi(1L)
                .nguoiDung(parent)
                .tieuDe("Sai thông tin")
                .trangThai(TrangThaiPhanHoi.CHOXULY)
                .build();

        when(phanHoiRepository.findFilteredFeedbacks(TrangThaiPhanHoi.CHOXULY, TenVaiTro.PHUHUYNH))
                .thenReturn(List.of(fb));

        List<FundraiserFeedbackResponse> list = feedbackService.getFeedbacks(TrangThaiPhanHoi.CHOXULY, TenVaiTro.PHUHUYNH);
        assertEquals(1, list.size());
        assertEquals(TenVaiTro.PHUHUYNH, list.get(0).getVaiTroNguoiGui());
    }

    @Test
    void testCreateStudentWithNonParentRoleThrows() {
        VaiTro donorRole = VaiTro.builder().maVaiTro(4L).tenVaiTro(TenVaiTro.NHATAITRO).build();
        NguoiDung donor = NguoiDung.builder().maNguoiDung(10L).vaiTro(donorRole).build();
        when(nguoiDungRepository.findById(10L)).thenReturn(Optional.of(donor));

        CreateOrUpdateStudentRequest req = CreateOrUpdateStudentRequest.builder()
                .hoTen("Em B")
                .lop("1A")
                .maPhuHuynh(10L)
                .build();

        AppException ex = assertThrows(AppException.class, () -> studentService.createStudent(req));
        assertEquals(ErrorCode.INVALID_KEY, ex.getErrorCode());
    }
}
