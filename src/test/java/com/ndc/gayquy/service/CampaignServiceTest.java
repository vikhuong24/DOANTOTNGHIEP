package com.ndc.gayquy.service;

import com.ndc.gayquy.common.enums.TrangThaiBaiDang;
import com.ndc.gayquy.common.exception.AppException;
import com.ndc.gayquy.common.exception.ErrorCode;
import com.ndc.gayquy.dto.fundraiser.CampaignDetailResponse;
import com.ndc.gayquy.dto.fundraiser.CreateCampaignRequest;
import com.ndc.gayquy.dto.fundraiser.UpdateCampaignRequest;
import com.ndc.gayquy.entity.NguoiDung;
import com.ndc.gayquy.entity.TTTaiTro;
import com.ndc.gayquy.repository.NguoiDungRepository;
import com.ndc.gayquy.repository.TTTaiTroRepository;
import com.ndc.gayquy.service.fundraiser.CampaignService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CampaignServiceTest {

    @Mock
    private TTTaiTroRepository ttTaiTroRepository;

    @Mock
    private NguoiDungRepository nguoiDungRepository;

    @InjectMocks
    private CampaignService campaignService;

    @Test
    void testCreateCampaignSuccess() {
        Long canBoId = 3L;
        NguoiDung canBo = NguoiDung.builder().maNguoiDung(canBoId).hoTen("Cán bộ Sương").build();

        CreateCampaignRequest request = new CreateCampaignRequest();
        request.setTieuDe("Chiến dịch ủng hộ máy đọc sách");
        request.setNoiDung("Nội dung chi tiết");
        request.setMucTieu(BigDecimal.valueOf(100000000));
        request.setNgayBatDau(LocalDateTime.now());
        request.setNgayKetThuc(LocalDateTime.now().plusMonths(3));

        when(nguoiDungRepository.findById(canBoId)).thenReturn(Optional.of(canBo));
        when(ttTaiTroRepository.save(any(TTTaiTro.class))).thenAnswer(i -> {
            TTTaiTro t = i.getArgument(0);
            t.setMaBaiTaiTro(1L);
            return t;
        });

        CampaignDetailResponse response = campaignService.createCampaign(canBoId, request);

        assertNotNull(response);
        assertEquals(1L, response.getMaBaiTaiTro());
        assertEquals("Chiến dịch ủng hộ máy đọc sách", response.getTieuDe());
        assertEquals(TrangThaiBaiDang.CHODUYET, response.getTrangThai());
    }

    @Test
    void testCreateCampaignNegativeGoalThrowsException() {
        Long canBoId = 3L;
        NguoiDung canBo = NguoiDung.builder().maNguoiDung(canBoId).build();
        when(nguoiDungRepository.findById(canBoId)).thenReturn(Optional.of(canBo));

        CreateCampaignRequest request = new CreateCampaignRequest();
        request.setTieuDe("Chiến dịch test");
        request.setNoiDung("Nội dung");
        request.setMucTieu(BigDecimal.valueOf(-1000));

        AppException ex = assertThrows(AppException.class, () -> campaignService.createCampaign(canBoId, request));
        assertEquals(ErrorCode.INVALID_AMOUNT, ex.getErrorCode());
    }

    @Test
    void testCreateCampaignEndDateBeforeStartDateThrowsException() {
        Long canBoId = 3L;
        NguoiDung canBo = NguoiDung.builder().maNguoiDung(canBoId).build();
        when(nguoiDungRepository.findById(canBoId)).thenReturn(Optional.of(canBo));

        CreateCampaignRequest request = new CreateCampaignRequest();
        request.setTieuDe("Chiến dịch test");
        request.setNoiDung("Nội dung");
        request.setMucTieu(BigDecimal.valueOf(50000000));
        request.setNgayBatDau(LocalDateTime.now().plusDays(10));
        request.setNgayKetThuc(LocalDateTime.now().plusDays(2)); // Kết thúc trước bắt đầu

        AppException ex = assertThrows(AppException.class, () -> campaignService.createCampaign(canBoId, request));
        assertEquals(ErrorCode.INVALID_KEY, ex.getErrorCode());
    }

    @Test
    void testUpdateEndedCampaignThrowsException() {
        Long campaignId = 1L;
        Long canBoId = 3L;
        NguoiDung canBo = NguoiDung.builder().maNguoiDung(canBoId).build();

        TTTaiTro campaign = TTTaiTro.builder()
                .maBaiTaiTro(campaignId)
                .canBo(canBo)
                .trangThai(TrangThaiBaiDang.KETTHUC) // Đã kết thúc
                .build();

        when(ttTaiTroRepository.findById(campaignId)).thenReturn(Optional.of(campaign));

        UpdateCampaignRequest updateReq = new UpdateCampaignRequest();
        updateReq.setTieuDe("Tiêu đề mới");

        AppException ex = assertThrows(AppException.class, () -> campaignService.updateCampaign(campaignId, canBoId, updateReq));
        assertEquals(ErrorCode.INVALID_STATUS_TRANSITION, ex.getErrorCode());
    }
}
