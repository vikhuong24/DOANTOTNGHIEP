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
import com.ndc.gayquy.dto.fundraiser.RequestSupplementRequest;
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
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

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

        when(deXuatTaiTroRepository.findByIdForUpdate(deXuatId)).thenReturn(Optional.of(deXuat));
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

        when(taiTroRepository.findByIdForUpdate(taiTroId)).thenReturn(Optional.of(taiTro));
        when(nguoiDungRepository.findById(canBoId)).thenReturn(Optional.of(canBo));
        when(taiTroRepository.save(any(TaiTro.class))).thenAnswer(i -> i.getArgument(0));

        ApprovalDecisionRequest request = new ApprovalDecisionRequest("TUCHOI", "Chiến dịch đã đủ kinh phí");
        PendingDonationResponse response = approvalService.processDonationApproval(taiTroId, canBoId, request);

        assertNotNull(response);
        assertEquals(TrangThaiTaiTro.TUCHOI, response.getTrangThai());
        assertEquals("Chiến dịch đã đủ kinh phí", taiTro.getLyDo());
    }

    @Test
    void testRequestSupplementSuccess() {
        Long taiTroId = 2L;
        Long canBoId = 3L;
        TaiTro taiTro = TaiTro.builder()
                .maTaiTro(taiTroId)
                .trangThai(TrangThaiTaiTro.CHOXACNHAN)
                .soTienDk(BigDecimal.valueOf(1000000))
                .build();
        NguoiDung canBo = NguoiDung.builder().maNguoiDung(canBoId).hoTen("Cán bộ Test").build();

        when(taiTroRepository.findByIdForUpdate(taiTroId)).thenReturn(Optional.of(taiTro));
        when(nguoiDungRepository.findById(canBoId)).thenReturn(Optional.of(canBo));
        when(taiTroRepository.save(any(TaiTro.class))).thenAnswer(i -> i.getArgument(0));

        PendingDonationResponse response = approvalService.requestSupplement(
                taiTroId, canBoId, new RequestSupplementRequest("Ảnh biên lai bị mờ, vui lòng tải lại"));

        assertEquals(TrangThaiTaiTro.CANBOSUNG, response.getTrangThai());
        assertEquals("Ảnh biên lai bị mờ, vui lòng tải lại", response.getLyDo());
    }

    @Test
    void testConfirmDonationAccumulatesActualAmountEvenWhenDifferentFromExpected() {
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
                .trangThai(TrangThaiTaiTro.CHOXACNHAN)
                .soTienDk(BigDecimal.valueOf(2000000))
                .build();

        NguoiDung canBo = NguoiDung.builder().maNguoiDung(canBoId).hoTen("Cán bộ Test").build();
        BigDecimal actualReceived = BigDecimal.valueOf(1500000);

        when(taiTroRepository.findByIdForUpdate(taiTroId)).thenReturn(Optional.of(taiTro));
        when(nguoiDungRepository.findById(canBoId)).thenReturn(Optional.of(canBo));
        when(taiTroRepository.markAsReceivedIfPendingConfirm(eq(taiTroId), eq(actualReceived), eq(canBo), any(), any()))
                .thenReturn(1);
        when(ttTaiTroRepository.congDonTongTienDaNhan(campaignId, actualReceived)).thenReturn(1);

        TTTaiTro updatedCampaign = TTTaiTro.builder()
                .maBaiTaiTro(campaignId)
                .tongTienDaNhan(BigDecimal.valueOf(11500000))
                .build();
        when(ttTaiTroRepository.findById(campaignId)).thenReturn(Optional.of(updatedCampaign));

        ConfirmDonationRequest request = new ConfirmDonationRequest(actualReceived, "Sao kê VCB thực nhận 1.5tr");
        ConfirmDonationResponse response = approvalService.confirmDonation(taiTroId, canBoId, request);

        assertNotNull(response);
        assertEquals(TrangThaiTaiTro.DANHAN, response.getTrangThai());
        assertEquals(actualReceived, response.getSoTienTt());
        assertEquals(BigDecimal.valueOf(11500000), response.getTongTienDaNhanMoi());
        verify(ttTaiTroRepository, times(1)).congDonTongTienDaNhan(campaignId, actualReceived);
    }

    @Test
    void testConfirmDonationFailsIfNotPendingConfirm() {
        Long taiTroId = 5L;
        Long canBoId = 3L;

        TaiTro taiTro = TaiTro.builder()
                .maTaiTro(taiTroId)
                .trangThai(TrangThaiTaiTro.DADUYET) // chưa upload minh chứng -> không được xác nhận nhận tiền
                .build();

        when(taiTroRepository.findByIdForUpdate(taiTroId)).thenReturn(Optional.of(taiTro));

        ConfirmDonationRequest request = new ConfirmDonationRequest(BigDecimal.valueOf(2000000), "Nhận");
        AppException ex = assertThrows(AppException.class, () -> approvalService.confirmDonation(taiTroId, canBoId, request));

        assertEquals(ErrorCode.INVALID_STATUS_TRANSITION, ex.getErrorCode());
    }

    @Test
    void testConfirmDonationTwiceRejectsSecondAttempt() {
        Long taiTroId = 5L;
        Long canBoId = 3L;

        TaiTro alreadyReceived = TaiTro.builder()
                .maTaiTro(taiTroId)
                .trangThai(TrangThaiTaiTro.DANHAN)
                .build();

        when(taiTroRepository.findByIdForUpdate(taiTroId)).thenReturn(Optional.of(alreadyReceived));

        ConfirmDonationRequest request = new ConfirmDonationRequest(BigDecimal.valueOf(2000000), "Xác nhận lại");
        AppException ex = assertThrows(AppException.class, () -> approvalService.confirmDonation(taiTroId, canBoId, request));

        assertEquals(ErrorCode.INVALID_STATUS_TRANSITION, ex.getErrorCode());
        verify(ttTaiTroRepository, never()).congDonTongTienDaNhan(any(), any());
    }

    @Test
    void testConcurrentConfirmDonationAccumulatesOnlyOnce() throws Exception {
        Long taiTroId = 6L;
        Long canBoId = 3L;
        Long campaignId = 1L;

        TTTaiTro campaign = TTTaiTro.builder().maBaiTaiTro(campaignId).tongTienDaNhan(BigDecimal.ZERO).build();
        TaiTro taiTro = TaiTro.builder()
                .maTaiTro(taiTroId)
                .baiTaiTro(campaign)
                .trangThai(TrangThaiTaiTro.CHOXACNHAN)
                .soTienDk(BigDecimal.valueOf(2000000))
                .build();
        NguoiDung canBo = NguoiDung.builder().maNguoiDung(canBoId).hoTen("Cán bộ").build();

        AtomicInteger atomicUpdates = new AtomicInteger(0);
        when(taiTroRepository.findByIdForUpdate(taiTroId)).thenReturn(Optional.of(taiTro));
        when(nguoiDungRepository.findById(canBoId)).thenReturn(Optional.of(canBo));
        when(taiTroRepository.markAsReceivedIfPendingConfirm(eq(taiTroId), any(), any(), any(), any()))
                .thenAnswer(inv -> atomicUpdates.compareAndSet(0, 1) ? 1 : 0);
        when(ttTaiTroRepository.congDonTongTienDaNhan(campaignId, BigDecimal.valueOf(2000000))).thenReturn(1);
        when(ttTaiTroRepository.findById(campaignId)).thenReturn(Optional.of(campaign));

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        Callable<Boolean> task = () -> {
            ready.countDown();
            start.await(5, TimeUnit.SECONDS);
            try {
                approvalService.confirmDonation(taiTroId, canBoId, new ConfirmDonationRequest(BigDecimal.valueOf(2000000), null));
                return true;
            } catch (AppException ex) {
                return false;
            }
        };

        Future<Boolean> f1 = pool.submit(task);
        Future<Boolean> f2 = pool.submit(task);
        ready.await(5, TimeUnit.SECONDS);
        start.countDown();

        int successCount = (f1.get() ? 1 : 0) + (f2.get() ? 1 : 0);
        pool.shutdown();

        assertEquals(1, successCount);
        verify(ttTaiTroRepository, times(1)).congDonTongTienDaNhan(campaignId, BigDecimal.valueOf(2000000));
    }

    @Test
    void testConfirmDonationZeroOrNegativeThrowsInvalidAmount() {
        Long taiTroId = 7L;
        Long canBoId = 3L;
        TaiTro taiTro = TaiTro.builder().maTaiTro(taiTroId).trangThai(TrangThaiTaiTro.CHOXACNHAN).soTienDk(BigDecimal.ZERO).build();
        NguoiDung canBo = NguoiDung.builder().maNguoiDung(canBoId).build();

        when(taiTroRepository.findByIdForUpdate(taiTroId)).thenReturn(Optional.of(taiTro));
        when(nguoiDungRepository.findById(canBoId)).thenReturn(Optional.of(canBo));

        assertThrows(AppException.class, () ->
                approvalService.confirmDonation(taiTroId, canBoId, new ConfirmDonationRequest(BigDecimal.ZERO, null)));
        assertThrows(AppException.class, () ->
                approvalService.confirmDonation(taiTroId, canBoId, new ConfirmDonationRequest(BigDecimal.valueOf(-1000), null)));
    }
}
