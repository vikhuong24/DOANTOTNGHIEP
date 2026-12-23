package com.ndc.gayquy.service;

import com.ndc.gayquy.common.enums.TrangThaiDotPhanBo;
import com.ndc.gayquy.common.enums.TrangThaiTaiTro;
import com.ndc.gayquy.dto.principal.FinancialReportResponse;
import com.ndc.gayquy.dto.principal.PrincipalDecisionRequest;
import com.ndc.gayquy.dto.principal.PrincipalDistributionResponse;
import com.ndc.gayquy.entity.DotPhanBo;
import com.ndc.gayquy.entity.NguoiDung;
import com.ndc.gayquy.entity.TTTaiTro;
import com.ndc.gayquy.repository.*;
import com.ndc.gayquy.service.principal.ApprovalService;
import com.ndc.gayquy.service.principal.ReportService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PrincipalReportAndApprovalTest {

    @Mock
    private TTTaiTroRepository ttTaiTroRepository;
    @Mock
    private DotPhanBoRepository dotPhanBoRepository;
    @Mock
    private CTPhanBoRepository ctPhanBoRepository;
    @Mock
    private NguoiDungRepository nguoiDungRepository;
    @Mock
    private TaiTroRepository taiTroRepository;

    @InjectMocks
    private ApprovalService principalApprovalService;

    @InjectMocks
    private ReportService principalReportService;

    @Test
    void testDecideDistributionRejectSetsStatusToTuChoi() {
        Long dotId = 10L;
        Long htId = 2L;

        TTTaiTro campaign = TTTaiTro.builder().maBaiTaiTro(1L).tieuDe("Chiến dịch A").build();
        DotPhanBo dot = DotPhanBo.builder()
                .maDotPhanBo(dotId)
                .baiTaiTro(campaign)
                .tenDot("Đợt 1")
                .tongTien(BigDecimal.valueOf(10_000_000))
                .trangThai(TrangThaiDotPhanBo.CHODUYET)
                .build();
        NguoiDung ht = NguoiDung.builder().maNguoiDung(htId).hoTen("Hiệu trưởng").build();

        when(dotPhanBoRepository.findByIdForUpdate(dotId)).thenReturn(Optional.of(dot));
        when(nguoiDungRepository.findById(htId)).thenReturn(Optional.of(ht));
        when(dotPhanBoRepository.save(any(DotPhanBo.class))).thenAnswer(i -> i.getArgument(0));
        when(ctPhanBoRepository.findByDotPhanBo_MaDotPhanBo(dotId)).thenReturn(Collections.emptyList());

        PrincipalDecisionRequest req = new PrincipalDecisionRequest("TUCHOI", "Vượt định mức");
        PrincipalDistributionResponse res = principalApprovalService.decideDistribution(dotId, htId, req);

        assertNotNull(res);
        assertEquals(TrangThaiDotPhanBo.TUCHOI, res.getTrangThai());
        assertEquals(TrangThaiDotPhanBo.TUCHOI, dot.getTrangThai());
    }

    @Test
    void testFinancialReportComputesBalanceFromDisbursedOnly() {
        when(taiTroRepository.tinhTongTienQuyenGop(List.of(TrangThaiTaiTro.DANHAN)))
                .thenReturn(BigDecimal.valueOf(50_000_000));
        when(ctPhanBoRepository.tinhTongTienGiaiNgan())
                .thenReturn(BigDecimal.valueOf(20_000_000));
        when(taiTroRepository.countByTrangThaiIn(List.of(TrangThaiTaiTro.DANHAN))).thenReturn(3L);
        when(ctPhanBoRepository.countDistinctHocSinhNhanHoTro()).thenReturn(5L);
        when(taiTroRepository.thongKeQuyenGopTheoThang(List.of(TrangThaiTaiTro.DANHAN)))
                .thenReturn(Collections.emptyList());
        when(ctPhanBoRepository.thongKeGiaiNganTheoThang()).thenReturn(Collections.emptyList());

        FinancialReportResponse report = principalReportService.getFinancialReport();

        assertEquals(BigDecimal.valueOf(50_000_000), report.getTongTienQuyenGop());
        assertEquals(BigDecimal.valueOf(20_000_000), report.getTongTienGiaiNgan());
        assertEquals(BigDecimal.valueOf(30_000_000), report.getSoDuQuyHienTai());
        assertEquals(5L, report.getTongSoHocSinhNhanHoTro());
    }
}
