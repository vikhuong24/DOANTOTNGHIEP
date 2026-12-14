package com.ndc.gayquy.service;

import com.ndc.gayquy.common.enums.TrangThaiDeXuat;
import com.ndc.gayquy.common.enums.TrangThaiTaiTro;
import com.ndc.gayquy.common.exception.AppException;
import com.ndc.gayquy.common.exception.ErrorCode;
import com.ndc.gayquy.dto.donor.DonationHistoryResponse;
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
}
