package com.ndc.gayquy.service;

import com.ndc.gayquy.common.enums.TrangThaiDeXuat;
import com.ndc.gayquy.common.enums.TrangThaiTaiTro;
import com.ndc.gayquy.common.exception.AppException;
import com.ndc.gayquy.common.exception.ErrorCode;
import com.ndc.gayquy.dto.fundraiser.ApprovalDecisionRequest;
import com.ndc.gayquy.dto.fundraiser.ConfirmDonationRequest;
import com.ndc.gayquy.dto.fundraiser.ConfirmDonationResponse;
import com.ndc.gayquy.dto.fundraiser.PendingDonationResponse;
import com.ndc.gayquy.dto.fundraiser.PendingProposalResponse;
import com.ndc.gayquy.entity.DeXuatTaiTro;
import com.ndc.gayquy.entity.NguoiDung;
import com.ndc.gayquy.entity.TaiTro;
import com.ndc.gayquy.entity.TTTaiTro;
import com.ndc.gayquy.repository.DeXuatTaiTroRepository;
import com.ndc.gayquy.repository.NguoiDungRepository;
import com.ndc.gayquy.repository.TaiTroRepository;
import com.ndc.gayquy.repository.TTTaiTroRepository;
import com.ndc.gayquy.service.fundraiser.ApprovalService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ApprovalServiceTest {

    @Mock
    private DeXuatTaiTroRepository deXuatTaiTroRepository;

    @Mock
    private TaiTroRepository taiTroRepository;

    @Mock
    private TTTaiTroRepository ttTaiTroRepository;

    @Mock
    private NguoiDungRepository nguoiDungRepository;

    @InjectMocks
    private ApprovalService approvalService;

    @Test
    void testApproveProposalSuccess() {
        Long deXuatId = 1L;
        Long canBoId = 3L;

        DeXuatTaiTro deXuat = DeXuatTaiTro.builder()
                .maDeXuat(deXuatId)
                .trangThai(TrangThaiDeXuat.CHODUYET)
                .soTienDx(BigDecimal.valueOf(5000000))
                .build();

        NguoiDung canBo = NguoiDung.builder().maNguoiDung(canBoId).hoTen("Cán bộ Test").build();

        when(deXuatTaiTroRepository.findById(deXuatId)).thenReturn(Optional.of(deXuat));
        when(nguoiDungRepository.findById(canBoId)).thenReturn(Optional.of(canBo));
        when(deXuatTaiTroRepository.save(any(DeXuatTaiTro.class))).thenAnswer(i -> i.getArgument(0));

        ApprovalDecisionRequest request = new ApprovalDecisionRequest("DADUYET", null);
        PendingProposalResponse response = approvalService.processProposalApproval(deXuatId, canBoId, request);

        assertNotNull(response);
        assertEquals(TrangThaiDeXuat.DADUYET, response.getTrangThai());
    }

    @Test
    void testRejectDonationSuccess() {
        Long taiTroId = 2L;
        Long canBoId = 3L;

        TaiTro taiTro = TaiTro.builder()
                .maTaiTro(taiTroId)
                .trangThai(TrangThaiTaiTro.CHODUYET)
                .soTienDk(BigDecimal.valueOf(1000000))
                .build();

        NguoiDung canBo = NguoiDung.builder().maNguoiDung(canBoId).hoTen("Cán bộ Test").build();

        when(taiTroRepository.findById(taiTroId)).thenReturn(Optional.of(taiTro));
        when(nguoiDungRepository.findById(canBoId)).thenReturn(Optional.of(canBo));
        when(taiTroRepository.save(any(TaiTro.class))).thenAnswer(i -> i.getArgument(0));

        ApprovalDecisionRequest request = new ApprovalDecisionRequest("TUCHOI", "Biên lai không hợp lệ");
        PendingDonationResponse response = approvalService.processDonationApproval(taiTroId, canBoId, request);

        assertNotNull(response);
        assertEquals(TrangThaiTaiTro.TUCHOI, response.getTrangThai());
        assertTrue(taiTro.getGhiChu().contains("Biên lai không hợp lệ"));
    }

    @Test
    void testConfirmDonationAccumulatesMoney() {
        Long taiTroId = 5L;
        Long canBoId = 3L;
        Long campaignId = 1L;

        TTTaiTro campaign = TTTaiTro.builder()
                .maBaiTaiTro(campaignId)
                .tongTienDaNhan(BigDecimal.valueOf(10000000))
                .build();

        TaiTro taiTro = TaiTro.builder()
                .maTaiTro(taiTroId)
                .baiTaiTro(campaign)
                .trangThai(TrangThaiTaiTro.DADUYET)
                .soTienDk(BigDecimal.valueOf(2000000))
                .build();

        NguoiDung canBo = NguoiDung.builder().maNguoiDung(canBoId).hoTen("Cán bộ Test").build();

        when(taiTroRepository.findById(taiTroId)).thenReturn(Optional.of(taiTro));
        when(nguoiDungRepository.findById(canBoId)).thenReturn(Optional.of(canBo));
        when(ttTaiTroRepository.congDonTongTienDaNhan(campaignId, BigDecimal.valueOf(2000000))).thenReturn(1);

        TTTaiTro updatedCampaign = TTTaiTro.builder()
                .maBaiTaiTro(campaignId)
                .tongTienDaNhan(BigDecimal.valueOf(12000000))
                .build();
        when(ttTaiTroRepository.findById(campaignId)).thenReturn(Optional.of(updatedCampaign));

        ConfirmDonationRequest request = new ConfirmDonationRequest(BigDecimal.valueOf(2000000), "Đã nhận VCB");
        ConfirmDonationResponse response = approvalService.confirmDonation(taiTroId, canBoId, request);

        assertNotNull(response);
        assertEquals(TrangThaiTaiTro.DANHAN, response.getTrangThai());
        assertEquals(BigDecimal.valueOf(2000000), response.getSoTienTt());
        assertEquals(BigDecimal.valueOf(12000000), response.getTongTienDaNhanMoi());
        verify(ttTaiTroRepository).congDonTongTienDaNhan(campaignId, BigDecimal.valueOf(2000000));
    }

    @Test
    void testConfirmDonationFailsIfNotApprovedFirst() {
        Long taiTroId = 5L;
        Long canBoId = 3L;

        TaiTro taiTro = TaiTro.builder()
                .maTaiTro(taiTroId)
                .trangThai(TrangThaiTaiTro.CHODUYET) // chưa được duyệt
                .build();

        when(taiTroRepository.findById(taiTroId)).thenReturn(Optional.of(taiTro));

        ConfirmDonationRequest request = new ConfirmDonationRequest(BigDecimal.valueOf(2000000), "Nhận");
        AppException ex = assertThrows(AppException.class, () -> approvalService.confirmDonation(taiTroId, canBoId, request));

        assertEquals(ErrorCode.INVALID_STATUS_TRANSITION, ex.getErrorCode());
    }
}
