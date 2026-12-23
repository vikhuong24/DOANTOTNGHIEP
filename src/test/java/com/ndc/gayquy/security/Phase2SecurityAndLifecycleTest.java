package com.ndc.gayquy.security;

import com.ndc.gayquy.common.enums.TenVaiTro;
import com.ndc.gayquy.common.enums.TrangThaiBaiDang;
import com.ndc.gayquy.common.enums.TrangThaiNguoiDung;
import com.ndc.gayquy.common.enums.TrangThaiTaiTro;
import com.ndc.gayquy.common.exception.AppException;
import com.ndc.gayquy.common.exception.ErrorCode;
import com.ndc.gayquy.dto.donor.DonationRegisterRequest;
import com.ndc.gayquy.dto.fundraiser.CampaignDetailResponse;
import com.ndc.gayquy.dto.fundraiser.CreateCampaignRequest;
import com.ndc.gayquy.dto.fundraiser.FundraiserEvidenceResponse;
import com.ndc.gayquy.dto.fundraiser.UpdateCampaignRequest;
import com.ndc.gayquy.dto.principal.PrincipalCampaignResponse;
import com.ndc.gayquy.dto.principal.PrincipalDecisionRequest;
import com.ndc.gayquy.entity.*;
import com.ndc.gayquy.repository.*;
import com.ndc.gayquy.service.common.FileStorageService;
import com.ndc.gayquy.service.donor.DonationService;
import com.ndc.gayquy.service.fundraiser.CampaignService;
import com.ndc.gayquy.service.fundraiser.EvidenceService;
import com.ndc.gayquy.service.principal.ApprovalService;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class Phase2SecurityAndLifecycleTest {

    @Mock private TTTaiTroRepository ttTaiTroRepository;
    @Mock private NguoiDungRepository nguoiDungRepository;
    @Mock private TaiTroRepository taiTroRepository;
    @Mock private DeXuatTaiTroRepository deXuatTaiTroRepository;
    @Mock private MinhChungRepository minhChungRepository;
    @Mock private DotPhanBoRepository dotPhanBoRepository;
    @Mock private FileStorageService fileStorageService;

    @Mock private JwtTokenProvider tokenProvider;
    @Mock private CustomUserDetailsService customUserDetailsService;

    @InjectMocks private CampaignService fundraiserCampaignService;
    @InjectMocks private EvidenceService fundraiserEvidenceService;
    @InjectMocks private com.ndc.gayquy.service.guest.CampaignService guestCampaignService;
    @InjectMocks private DonationService donorDonationService;
    @InjectMocks private ApprovalService principalApprovalService;
    @InjectMocks private JwtAuthenticationFilter jwtAuthenticationFilter;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void testCreateCampaignWithDaDuyetIsRejected() {
        Long canBoId = 3L;
        when(nguoiDungRepository.findById(canBoId)).thenReturn(Optional.of(NguoiDung.builder().maNguoiDung(canBoId).build()));

        CreateCampaignRequest req = new CreateCampaignRequest();
        req.setTieuDe("Chiến dịch tự duyệt");
        req.setNoiDung("Nội dung chi tiết");
        req.setMucTieu(BigDecimal.valueOf(10_000_000));
        req.setTrangThai(TrangThaiBaiDang.DADUYET);

        AppException ex = assertThrows(AppException.class, () -> fundraiserCampaignService.createCampaign(canBoId, req));
        assertEquals(ErrorCode.INVALID_STATUS_TRANSITION, ex.getErrorCode());
    }

    @Test
    void testUpdateCampaignToDaDuyetIsRejected() {
        Long campaignId = 1L;
        Long canBoId = 3L;
        NguoiDung canBo = NguoiDung.builder().maNguoiDung(canBoId).build();
        TTTaiTro campaign = TTTaiTro.builder()
                .maBaiTaiTro(campaignId)
                .canBo(canBo)
                .trangThai(TrangThaiBaiDang.CHODUYET)
                .build();

        when(ttTaiTroRepository.findById(campaignId)).thenReturn(Optional.of(campaign));

        UpdateCampaignRequest req = new UpdateCampaignRequest();
        req.setTrangThai(TrangThaiBaiDang.DADUYET);

        AppException ex = assertThrows(AppException.class, () -> fundraiserCampaignService.updateCampaign(campaignId, canBoId, req));
        assertEquals(ErrorCode.INVALID_STATUS_TRANSITION, ex.getErrorCode());
    }

    @Test
    void testPrincipalCanApprovePendingCampaign() {
        Long campaignId = 1L;
        Long htId = 2L;
        TTTaiTro campaign = TTTaiTro.builder().maBaiTaiTro(campaignId).trangThai(TrangThaiBaiDang.CHODUYET).build();
        NguoiDung ht = NguoiDung.builder().maNguoiDung(htId).hoTen("Hiệu trưởng").build();

        when(ttTaiTroRepository.findByIdForUpdate(campaignId)).thenReturn(Optional.of(campaign));
        when(nguoiDungRepository.findById(htId)).thenReturn(Optional.of(ht));
        when(ttTaiTroRepository.save(any(TTTaiTro.class))).thenAnswer(i -> i.getArgument(0));

        PrincipalCampaignResponse res = principalApprovalService.decideCampaign(
                campaignId, htId, new PrincipalDecisionRequest("DADUYET", null));
        assertEquals(TrangThaiBaiDang.DADUYET, res.getTrangThai());
    }

    @Test
    void testJwtFilterRejectsLockedAccountToken() throws Exception {
        VaiTro role = VaiTro.builder().maVaiTro(3L).tenVaiTro(TenVaiTro.CANBO).build();
        NguoiDung lockedUser = NguoiDung.builder()
                .maNguoiDung(3L)
                .tenDangNhap("canbo1")
                .trangThai(TrangThaiNguoiDung.KHOA)
                .vaiTro(role)
                .build();
        CustomUserDetails details = new CustomUserDetails(lockedUser);

        when(tokenProvider.validateToken("valid-jwt")).thenReturn(true);
        when(tokenProvider.getUsernameFromToken("valid-jwt")).thenReturn("canbo1");
        when(customUserDetailsService.loadUserByUsername("canbo1")).thenReturn(details);

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer valid-jwt");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        jwtAuthenticationFilter.doFilter(request, response, chain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(chain).doFilter(request, response);
    }

    @Test
    void testGuestCannotViewUnapprovedCampaignDetail() {
        Long campaignId = 9L;
        TTTaiTro draft = TTTaiTro.builder().maBaiTaiTro(campaignId).trangThai(TrangThaiBaiDang.NHAP).build();
        when(ttTaiTroRepository.findById(campaignId)).thenReturn(Optional.of(draft));

        AppException ex = assertThrows(AppException.class, () -> guestCampaignService.layChiTietBaiDang(campaignId));
        assertEquals(ErrorCode.BAI_TAI_TRO_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void testDonorCannotDonateToUnapprovedCampaign() {
        Long donorId = 10L;
        Long campaignId = 9L;
        NguoiDung donor = NguoiDung.builder().maNguoiDung(donorId).build();
        TTTaiTro pending = TTTaiTro.builder().maBaiTaiTro(campaignId).trangThai(TrangThaiBaiDang.CHODUYET).build();

        when(nguoiDungRepository.findById(donorId)).thenReturn(Optional.of(donor));
        when(ttTaiTroRepository.findById(campaignId)).thenReturn(Optional.of(pending));

        DonationRegisterRequest req = new DonationRegisterRequest();
        req.setMaBaiTaiTro(campaignId);
        req.setSoTienDk(BigDecimal.valueOf(500_000));

        AppException ex = assertThrows(AppException.class, () -> donorDonationService.registerDonation(donorId, req));
        assertEquals(ErrorCode.INVALID_STATUS_TRANSITION, ex.getErrorCode());
    }

    @Test
    void testDonorCanDonateToApprovedActiveCampaign() {
        Long donorId = 10L;
        Long campaignId = 1L;
        NguoiDung donor = NguoiDung.builder().maNguoiDung(donorId).hoTen("Nhà hảo tâm").build();
        TTTaiTro active = TTTaiTro.builder()
                .maBaiTaiTro(campaignId)
                .trangThai(TrangThaiBaiDang.DADUYET)
                .ngayKetThuc(LocalDateTime.now().plusDays(10))
                .build();

        when(nguoiDungRepository.findById(donorId)).thenReturn(Optional.of(donor));
        when(ttTaiTroRepository.findById(campaignId)).thenReturn(Optional.of(active));
        when(taiTroRepository.save(any(TaiTro.class))).thenAnswer(i -> {
            TaiTro t = i.getArgument(0);
            t.setMaTaiTro(77L);
            return t;
        });

        DonationRegisterRequest req = new DonationRegisterRequest();
        req.setMaBaiTaiTro(campaignId);
        req.setSoTienDk(BigDecimal.valueOf(500_000));

        Long taiTroId = donorDonationService.registerDonation(donorId, req);
        assertEquals(77L, taiTroId);
    }

    @Test
    void testFundraiserCannotViewOtherFundraiserCampaignOrUpdateOtherEvidence() {
        Long ownerId = 3L;
        Long otherId = 4L;
        NguoiDung owner = NguoiDung.builder().maNguoiDung(ownerId).build();

        TTTaiTro campaign = TTTaiTro.builder().maBaiTaiTro(1L).canBo(owner).trangThai(TrangThaiBaiDang.NHAP).build();
        when(ttTaiTroRepository.findById(1L)).thenReturn(Optional.of(campaign));

        AppException campEx = assertThrows(AppException.class,
                () -> fundraiserCampaignService.getCampaignDetail(1L, otherId));
        assertEquals(ErrorCode.UNAUTHORIZED, campEx.getErrorCode());

        MinhChung evidence = MinhChung.builder().maMinhChung(5L).nguoiDung(owner).baiTaiTro(campaign).build();
        when(minhChungRepository.findById(5L)).thenReturn(Optional.of(evidence));

        AppException evEx = assertThrows(AppException.class,
                () -> fundraiserEvidenceService.updateEvidence(5L, otherId, null, null, null, null, null, "Sửa trộm"));
        assertEquals(ErrorCode.UNAUTHORIZED, evEx.getErrorCode());
    }

    @Test
    void testOwnerCanViewOwnCampaignAndUpdateOwnEvidence() {
        Long ownerId = 3L;
        NguoiDung owner = NguoiDung.builder().maNguoiDung(ownerId).hoTen("Cán bộ 3").build();
        TTTaiTro campaign = TTTaiTro.builder()
                .maBaiTaiTro(1L)
                .tieuDe("Chiến dịch của tôi")
                .canBo(owner)
                .trangThai(TrangThaiBaiDang.NHAP)
                .build();
        MinhChung evidence = MinhChung.builder()
                .maMinhChung(5L)
                .nguoiDung(owner)
                .baiTaiTro(campaign)
                .duongDanTep("/uploads/evidences/a.jpg")
                .build();

        when(ttTaiTroRepository.findById(1L)).thenReturn(Optional.of(campaign));
        when(minhChungRepository.findById(5L)).thenReturn(Optional.of(evidence));
        when(nguoiDungRepository.findById(ownerId)).thenReturn(Optional.of(owner));
        when(minhChungRepository.save(any(MinhChung.class))).thenAnswer(i -> i.getArgument(0));

        CampaignDetailResponse detail = fundraiserCampaignService.getCampaignDetail(1L, ownerId);
        assertEquals("Chiến dịch của tôi", detail.getTieuDe());

        FundraiserEvidenceResponse evRes = fundraiserEvidenceService.updateEvidence(
                5L, ownerId, null, null, null, null, null, "Cập nhật mô tả hợp lệ");
        assertEquals("Cập nhật mô tả hợp lệ", evRes.getMoTa());
    }
}
