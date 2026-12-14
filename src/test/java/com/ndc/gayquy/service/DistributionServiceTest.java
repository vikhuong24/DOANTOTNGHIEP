package com.ndc.gayquy.service;

import com.ndc.gayquy.common.enums.TrangThaiBaiDang;
import com.ndc.gayquy.common.enums.TrangThaiDotPhanBo;
import com.ndc.gayquy.common.exception.AppException;
import com.ndc.gayquy.common.exception.ErrorCode;
import com.ndc.gayquy.dto.fundraiser.CreateDistributionRequest;
import com.ndc.gayquy.dto.fundraiser.DistributionDetailItemRequest;
import com.ndc.gayquy.dto.fundraiser.DistributionResponse;
import com.ndc.gayquy.entity.CTPhanBo;
import com.ndc.gayquy.entity.DotPhanBo;
import com.ndc.gayquy.entity.HocSinh;
import com.ndc.gayquy.entity.NguoiDung;
import com.ndc.gayquy.entity.TTTaiTro;
import com.ndc.gayquy.repository.CTPhanBoRepository;
import com.ndc.gayquy.repository.DotPhanBoRepository;
import com.ndc.gayquy.repository.HocSinhRepository;
import com.ndc.gayquy.repository.NguoiDungRepository;
import com.ndc.gayquy.repository.TTTaiTroRepository;
import com.ndc.gayquy.service.fundraiser.DistributionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DistributionServiceTest {

    @Mock
    private DotPhanBoRepository dotPhanBoRepository;

    @Mock
    private CTPhanBoRepository ctPhanBoRepository;

    @Mock
    private TTTaiTroRepository ttTaiTroRepository;

    @Mock
    private HocSinhRepository hocSinhRepository;

    @Mock
    private NguoiDungRepository nguoiDungRepository;

    @InjectMocks
    private DistributionService distributionService;

    @Test
    void testCreateDistributionExceedingCampaignBudgetThrowsException() {
        Long canBoId = 3L;
        Long campaignId = 1L;

        NguoiDung canBo = NguoiDung.builder().maNguoiDung(canBoId).build();
        TTTaiTro campaign = TTTaiTro.builder()
                .maBaiTaiTro(campaignId)
                .trangThai(TrangThaiBaiDang.DADUYET)
                .tongTienDaNhan(BigDecimal.valueOf(10000000)) // Chỉ nhận được 10 triệu
                .build();

        when(nguoiDungRepository.findById(canBoId)).thenReturn(Optional.of(canBo));
        when(ttTaiTroRepository.findById(campaignId)).thenReturn(Optional.of(campaign));

        HocSinh hs = HocSinh.builder().maHocSinh(1L).hoTen("Em A").build();
        when(hocSinhRepository.findAllById(any())).thenReturn(List.of(hs));

        CreateDistributionRequest request = new CreateDistributionRequest();
        request.setMaBaiTaiTro(campaignId);
        request.setTenDot("Đợt phân bổ đợt 1");
        request.setNgayTrao(LocalDateTime.now());
        DistributionDetailItemRequest item = new DistributionDetailItemRequest();
        item.setMaHocSinh(1L);
        item.setSoTien(BigDecimal.valueOf(20000000)); // Phân bổ 20 triệu > 10 triệu
        request.setChiTietPhanBo(List.of(item));

        AppException ex = assertThrows(AppException.class, () -> distributionService.createDistribution(canBoId, request));
        assertEquals(ErrorCode.INVALID_AMOUNT, ex.getErrorCode());
    }

    @Test
    void testMarkAsDisbursedSuccess() {
        Long dotId = 1L;
        Long canBoId = 3L;

        DotPhanBo dot = DotPhanBo.builder()
                .maDotPhanBo(dotId)
                .trangThai(TrangThaiDotPhanBo.DADUYET) // Đã duyệt bởi hiệu trưởng
                .tongTien(BigDecimal.valueOf(50000000))
                .build();

        when(dotPhanBoRepository.findById(dotId)).thenReturn(Optional.of(dot));
        when(dotPhanBoRepository.save(any(DotPhanBo.class))).thenAnswer(i -> i.getArgument(0));
        when(ctPhanBoRepository.findByDotPhanBo_MaDotPhanBo(dotId)).thenReturn(Collections.emptyList());

        DistributionResponse response = distributionService.markAsDisbursed(dotId, canBoId);

        assertNotNull(response);
        assertEquals(TrangThaiDotPhanBo.DATRAO, response.getTrangThai());
    }

    @Test
    void testMarkAsDisbursedFailsIfNotApproved() {
        Long dotId = 1L;
        Long canBoId = 3L;

        DotPhanBo dot = DotPhanBo.builder()
                .maDotPhanBo(dotId)
                .trangThai(TrangThaiDotPhanBo.CHODUYET) // Đang chờ duyệt, chưa duyệt
                .build();

        when(dotPhanBoRepository.findById(dotId)).thenReturn(Optional.of(dot));

        AppException ex = assertThrows(AppException.class, () -> distributionService.markAsDisbursed(dotId, canBoId));
        assertEquals(ErrorCode.INVALID_STATUS_TRANSITION, ex.getErrorCode());
    }
}
