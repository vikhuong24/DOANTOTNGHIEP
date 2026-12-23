package com.ndc.gayquy.service;

import com.ndc.gayquy.common.enums.TrangThaiBaiDang;
import com.ndc.gayquy.common.enums.TrangThaiDeXuat;
import com.ndc.gayquy.common.enums.TrangThaiTaiTro;
import com.ndc.gayquy.common.exception.AppException;
import com.ndc.gayquy.common.exception.ErrorCode;
import com.ndc.gayquy.config.PaymentProperties;
import com.ndc.gayquy.dto.donor.DonationHistoryResponse;
import com.ndc.gayquy.dto.donor.DonationRegisterRequest;
import com.ndc.gayquy.dto.donor.DonorDonationDetailResponse;
import com.ndc.gayquy.dto.donor.SubmitPaymentProofRequest;
import com.ndc.gayquy.entity.DeXuatTaiTro;
import com.ndc.gayquy.entity.NguoiDung;
import com.ndc.gayquy.entity.TTTaiTro;
import com.ndc.gayquy.entity.TaiTro;
import com.ndc.gayquy.repository.*;
import com.ndc.gayquy.service.donor.DonationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DonationServiceTest {

    @Mock
    private TaiTroRepository taiTroRepository;

    @Mock
    private DeXuatTaiTroRepository deXuatTaiTroRepository;

    @Mock
    private TTTaiTroRepository ttTaiTroRepository;

    @Mock
    private NguoiDungRepository nguoiDungRepository;

    @Mock
    private MinhChungRepository minhChungRepository;

    @InjectMocks
    private DonationService donationService;

    @Test
    void getDonationHistory_ShouldReturnOnlyCurrentUserDonationsAndProposals() {
        Long currentUserId = 10L;
        NguoiDung currentUser = NguoiDung.builder().maNguoiDung(currentUserId).hoTen("Nhà hảo tâm A").build();
        TTTaiTro campaign = TTTaiTro.builder().maBaiTaiTro(1L).tieuDe("Quỹ học bổng").build();

        TaiTro taiTroDaNhan = TaiTro.builder()
                .maTaiTro(101L)
                .nguoiDung(currentUser)
                .baiTaiTro(campaign)
                .tenHienThi("Nhà hảo tâm A")
                .soTienDk(new BigDecimal("500000"))
                .soTienTt(new BigDecimal("500000"))
                .trangThai(TrangThaiTaiTro.DANHAN)
                .ngayGui(LocalDateTime.now())
                .build();

        TaiTro taiTroChoDuyet = TaiTro.builder()
                .maTaiTro(102L)
                .nguoiDung(currentUser)
                .baiTaiTro(campaign)
                .tenHienThi("Nhà hảo tâm A")
                .soTienDk(new BigDecimal("300000"))
                .soTienTt(BigDecimal.ZERO)
                .trangThai(TrangThaiTaiTro.CHODUYET)
                .ngayGui(LocalDateTime.now().minusDays(1))
                .build();

        DeXuatTaiTro deXuat = DeXuatTaiTro.builder()
                .maDeXuat(201L)
                .nguoiDung(currentUser)
                .baiTaiTro(campaign)
                .tieuDe("Tài trợ sách vở")
                .soTienDx(new BigDecimal("1000000"))
                .trangThai(TrangThaiDeXuat.CHODUYET)
                .ngayGui(LocalDateTime.now())
                .build();

        when(taiTroRepository.findByNguoiDungIdOrderByNgayGuiDesc(currentUserId))
                .thenReturn(List.of(taiTroDaNhan, taiTroChoDuyet));
        when(deXuatTaiTroRepository.findByNguoiDungIdOrderByNgayGuiDesc(currentUserId))
                .thenReturn(List.of(deXuat));

        DonationHistoryResponse response = donationService.getDonationHistory(currentUserId);

        assertNotNull(response);
        assertEquals(new BigDecimal("500000"), response.getTongTienDongGopThanhCong());
        assertEquals(2, response.getDanhSachDongGop().size());
        assertEquals(1, response.getDanhSachDeXuat().size());

        verify(taiTroRepository, times(1)).findByNguoiDungIdOrderByNgayGuiDesc(currentUserId);
        verify(deXuatTaiTroRepository, times(1)).findByNguoiDungIdOrderByNgayGuiDesc(currentUserId);
        verify(taiTroRepository, never()).findAll();
        verify(deXuatTaiTroRepository, never()).findAll();
    }

    @Test
    void getDonationHistory_WhenUserIdIsNull_ShouldThrowUnauthenticated() {
        AppException ex = assertThrows(AppException.class, () -> donationService.getDonationHistory(null));
        assertEquals(ErrorCode.UNAUTHENTICATED, ex.getErrorCode());
        verifyNoInteractions(taiTroRepository, deXuatTaiTroRepository);
    }

    @Test
    void registerDonation_ShouldCreatePendingWithoutImage() {
        Long userId = 10L;
        NguoiDung donor = NguoiDung.builder().maNguoiDung(userId).hoTen("NHT A").build();
        TTTaiTro campaign = TTTaiTro.builder().maBaiTaiTro(1L).tieuDe("Học bổng").trangThai(TrangThaiBaiDang.DADUYET).build();

        when(nguoiDungRepository.findById(userId)).thenReturn(java.util.Optional.of(donor));
        when(ttTaiTroRepository.findById(1L)).thenReturn(java.util.Optional.of(campaign));
        when(taiTroRepository.save(any(TaiTro.class))).thenAnswer(inv -> {
            TaiTro t = inv.getArgument(0);
            t.setMaTaiTro(99L);
            return t;
        });

        DonationRegisterRequest req = DonationRegisterRequest.builder()
                .maBaiTaiTro(1L)
                .soTienDk(new BigDecimal("500000"))
                .ghiChu("Ủng hộ học bổng")
                .build();

        Long id = donationService.registerDonation(userId, req);
        assertEquals(99L, id);
        verify(taiTroRepository).save(argThat(t ->
                t.getTrangThai() == TrangThaiTaiTro.CHODUYET &&
                t.getAnhGiaoDich() == null &&
                BigDecimal.ZERO.compareTo(t.getSoTienTt()) == 0
        ));
    }

    @Test
    void submitPaymentProof_WhenNotApproved_ShouldThrowInvalidStatusTransition() {
        Long userId = 10L;
        NguoiDung donor = NguoiDung.builder().maNguoiDung(userId).build();
        TaiTro pending = TaiTro.builder().maTaiTro(50L).nguoiDung(donor).trangThai(TrangThaiTaiTro.CHODUYET).build();

        when(taiTroRepository.findByIdForUpdate(50L)).thenReturn(java.util.Optional.of(pending));

        SubmitPaymentProofRequest req = SubmitPaymentProofRequest.builder()
                .anhGiaoDich("/uploads/receipts/test.png")
                .build();

        AppException ex = assertThrows(AppException.class, () -> donationService.submitPaymentProof(userId, 50L, req));
        assertEquals(ErrorCode.INVALID_STATUS_TRANSITION, ex.getErrorCode());
    }

    @Test
    void submitPaymentProof_WhenApproved_ShouldTransitionToChoXacNhan() {
        Long userId = 10L;
        NguoiDung donor = NguoiDung.builder().maNguoiDung(userId).build();
        TTTaiTro campaign = TTTaiTro.builder().maBaiTaiTro(1L).tieuDe("Học bổng").build();
        TaiTro approved = TaiTro.builder()
                .maTaiTro(50L)
                .nguoiDung(donor)
                .baiTaiTro(campaign)
                .soTienDk(new BigDecimal("500000"))
                .trangThai(TrangThaiTaiTro.DADUYET)
                .build();

        when(taiTroRepository.findByIdForUpdate(50L)).thenReturn(java.util.Optional.of(approved));
        when(taiTroRepository.save(any(TaiTro.class))).thenAnswer(inv -> inv.getArgument(0));

        SubmitPaymentProofRequest req = SubmitPaymentProofRequest.builder()
                .anhGiaoDich("/uploads/receipts/test.png")
                .ghiChu("Đã chuyển khoản VCB")
                .build();

        DonorDonationDetailResponse res = donationService.submitPaymentProof(userId, 50L, req);
        assertEquals(TrangThaiTaiTro.CHOXACNHAN, res.getTrangThai());
        assertEquals("/uploads/receipts/test.png", res.getAnhGiaoDich());
        assertNotNull(res.getThongTinThanhToan());
        AppException duplicate = assertThrows(AppException.class,
                () -> donationService.submitPaymentProof(userId, 50L, req));
        assertEquals(ErrorCode.INVALID_STATUS_TRANSITION, duplicate.getErrorCode());
        org.mockito.Mockito.verify(taiTroRepository).save(approved);
    }

    @Test
    void getDonationDetail_WhenDifferentOwner_ShouldThrowUnauthorized() {
        NguoiDung owner = NguoiDung.builder().maNguoiDung(10L).build();
        TaiTro taiTro = TaiTro.builder().maTaiTro(50L).nguoiDung(owner).trangThai(TrangThaiTaiTro.DADUYET).build();
        when(taiTroRepository.findById(50L)).thenReturn(java.util.Optional.of(taiTro));

        AppException ex = assertThrows(AppException.class, () -> donationService.getDonationDetail(999L, 50L));
        assertEquals(ErrorCode.UNAUTHORIZED, ex.getErrorCode());
    }
}
