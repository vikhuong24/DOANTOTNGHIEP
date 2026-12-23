package com.ndc.gayquy.service;

import com.ndc.gayquy.common.enums.TenVaiTro;
import com.ndc.gayquy.common.enums.TrangThaiBaiDang;
import com.ndc.gayquy.common.enums.TrangThaiDotPhanBo;
import com.ndc.gayquy.common.enums.TrangThaiTaiTro;
import com.ndc.gayquy.common.exception.AppException;
import com.ndc.gayquy.common.exception.ErrorCode;
import com.ndc.gayquy.dto.donor.CampaignProgressResponse;
import com.ndc.gayquy.dto.fundraiser.ConfirmDonationRequest;
import com.ndc.gayquy.dto.principal.PrincipalCampaignResponse;
import com.ndc.gayquy.dto.principal.PrincipalDecisionRequest;
import com.ndc.gayquy.dto.principal.PrincipalDistributionResponse;
import com.ndc.gayquy.entity.DotPhanBo;
import com.ndc.gayquy.entity.NguoiDung;
import com.ndc.gayquy.entity.TTTaiTro;
import com.ndc.gayquy.entity.TaiTro;
import com.ndc.gayquy.repository.*;
import com.ndc.gayquy.service.ai.AiContextBuilderService;
import com.ndc.gayquy.service.common.FileStorageService;
import com.ndc.gayquy.service.donor.DonationService;
import com.ndc.gayquy.service.fundraiser.ApprovalService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class Phase4PolishAndSecurityTest {

    @Mock private TTTaiTroRepository ttTaiTroRepository;
    @Mock private DotPhanBoRepository dotPhanBoRepository;
    @Mock private CTPhanBoRepository ctPhanBoRepository;
    @Mock private NguoiDungRepository nguoiDungRepository;
    @Mock private TaiTroRepository taiTroRepository;
    @Mock private DeXuatTaiTroRepository deXuatTaiTroRepository;
    @Mock private MinhChungRepository minhChungRepository;
    @Mock private HocSinhRepository hocSinhRepository;

    @InjectMocks private com.ndc.gayquy.service.principal.ApprovalService principalApprovalService;
    @InjectMocks private ApprovalService fundraiserApprovalSvc;
    @InjectMocks private DonationService donorDonationService;

    @Test
    void testPrincipalRejectSavesLyDoTuChoiOnCampaignAndDistribution() {
        NguoiDung ht = NguoiDung.builder().maNguoiDung(2L).hoTen("Hiệu trưởng").build();
        TTTaiTro campaign = TTTaiTro.builder().maBaiTaiTro(1L).trangThai(TrangThaiBaiDang.CHODUYET).build();
        DotPhanBo dot = DotPhanBo.builder().maDotPhanBo(5L).baiTaiTro(campaign).trangThai(TrangThaiDotPhanBo.CHODUYET).build();

        when(ttTaiTroRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(campaign));
        when(dotPhanBoRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(dot));
        when(nguoiDungRepository.findById(2L)).thenReturn(Optional.of(ht));
        when(ttTaiTroRepository.save(any(TTTaiTro.class))).thenAnswer(i -> i.getArgument(0));
        when(dotPhanBoRepository.save(any(DotPhanBo.class))).thenAnswer(i -> i.getArgument(0));
        when(ctPhanBoRepository.findByDotPhanBo_MaDotPhanBo(5L)).thenReturn(Collections.emptyList());

        PrincipalCampaignResponse campRes = principalApprovalService.decideCampaign(
                1L, 2L, new PrincipalDecisionRequest("TUCHOI", "Thiếu dự toán chi tiết"));
        assertEquals("Thiếu dự toán chi tiết", campRes.getLyDoTuChoi());

        PrincipalDistributionResponse distRes = principalApprovalService.decideDistribution(
                5L, 2L, new PrincipalDecisionRequest("TUCHOI", "Chưa đủ minh chứng"));
        assertEquals("Chưa đủ minh chứng", distRes.getLyDoTuChoi());
        assertEquals(TrangThaiDotPhanBo.TUCHOI, distRes.getTrangThai());
    }

    @Test
    void testConfirmDonationWithDiscrepancyRequiresNote() {
        TaiTro taiTro = TaiTro.builder()
                .maTaiTro(10L)
                .trangThai(TrangThaiTaiTro.CHOXACNHAN)
                .soTienDk(BigDecimal.valueOf(1_000_000))
                .build();
        NguoiDung canBo = NguoiDung.builder().maNguoiDung(3L).build();

        when(taiTroRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(taiTro));
        when(nguoiDungRepository.findById(3L)).thenReturn(Optional.of(canBo));

        AppException ex = assertThrows(AppException.class, () ->
                fundraiserApprovalSvc.confirmDonation(10L, 3L, new ConfirmDonationRequest(BigDecimal.valueOf(800_000), "   ")));
        assertEquals(ErrorCode.INVALID_KEY, ex.getErrorCode());
    }

    @Test
    void testFileStorageRejectsSpoofedExtensionMagicBytes() {
        FileStorageService storage = new FileStorageService();
        MockMultipartFile spoofed = new MockMultipartFile(
                "file", "fake.jpg", "image/jpeg", "<html>not a real jpeg</html>".getBytes());

        AppException ex = assertThrows(AppException.class, () -> storage.storeFile(spoofed, "evidences"));
        assertEquals(ErrorCode.INVALID_KEY, ex.getErrorCode());
    }

    @Test
    void testAiContextBuilderUsesCountQueriesInsteadOfFindAll() {
        when(hocSinhRepository.count()).thenReturn(15L);
        when(hocSinhRepository.countDistinctClasses()).thenReturn(4L);
        when(hocSinhRepository.countStudentsGroupByLoaiHoTro()).thenReturn(Collections.emptyList());

        AiContextBuilderService ctxBuilder = new AiContextBuilderService(
                null, null, null, null, null,
                null, null, null, null, null,
                hocSinhRepository
        );

        String ctx = ctxBuilder.buildContext(TenVaiTro.NHATAITRO, 10L);
        assertTrue(ctx.contains("15 em"));
        verify(hocSinhRepository, never()).findAll();
        verify(hocSinhRepository, times(1)).count();
    }

    @Test
    void testGetCampaignsProgressUsesBatchMinhChungAndEffectiveStatus() {
        TTTaiTro overdue = TTTaiTro.builder()
                .maBaiTaiTro(9L)
                .tieuDe("Quá hạn")
                .trangThai(TrangThaiBaiDang.DADUYET)
                .ngayKetThuc(LocalDateTime.now().minusDays(2))
                .mucTieu(BigDecimal.valueOf(10_000_000))
                .tongTienDaNhan(BigDecimal.valueOf(5_000_000))
                .build();
        TaiTro t = TaiTro.builder().maTaiTro(1L).baiTaiTro(overdue).trangThai(TrangThaiTaiTro.DANHAN)
                .soTienTt(BigDecimal.valueOf(5_000_000)).build();

        when(taiTroRepository.findByNguoiDung_MaNguoiDung(10L)).thenReturn(List.of(t));
        when(minhChungRepository.findByBaiTaiTro_MaBaiTaiTroIn(List.of(9L))).thenReturn(Collections.emptyList());

        List<CampaignProgressResponse> res = donorDonationService.getCampaignsProgress(10L);
        assertEquals(1, res.size());
        assertEquals(TrangThaiBaiDang.KETTHUC, res.get(0).getTrangThai());
        verify(minhChungRepository, times(1)).findByBaiTaiTro_MaBaiTaiTroIn(List.of(9L));
        verify(minhChungRepository, never()).findByBaiTaiTro_MaBaiTaiTro(any());
    }
}
