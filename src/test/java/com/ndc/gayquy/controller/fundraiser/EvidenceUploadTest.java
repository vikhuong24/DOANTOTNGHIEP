package com.ndc.gayquy.controller.fundraiser;

import com.ndc.gayquy.common.enums.TenVaiTro;
import com.ndc.gayquy.common.exception.*;
import com.ndc.gayquy.config.*;
import com.ndc.gayquy.controller.guest.PublicDistributionController;
import com.ndc.gayquy.entity.*;
import com.ndc.gayquy.repository.*;
import com.ndc.gayquy.security.*;
import com.ndc.gayquy.service.fundraiser.EvidenceService;
import com.ndc.gayquy.dto.fundraiser.FundraiserEvidenceResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest({EvidenceController.class, PublicDistributionController.class})
@Import({SecurityConfig.class, OpenApiConfig.class,
        org.springdoc.core.configuration.SpringDocConfiguration.class,
        org.springdoc.core.properties.SpringDocConfigProperties.class,
        org.springdoc.webmvc.core.configuration.SpringDocWebMvcConfiguration.class})
class EvidenceUploadTest {
    @Autowired MockMvc mvc;
    @MockBean EvidenceService service;
    @MockBean JwtTokenProvider tokens;
    @MockBean CustomUserDetailsService users;
    @MockBean CTPhanBoRepository batches;
    @MockBean MinhChungRepository evidence;

    @Test void openApi() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/guest/distributions'].get.tags").value(org.hamcrest.Matchers.contains("Guest")))
                .andExpect(jsonPath("$.tags[*].name").value(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.hasItem("public-distribution-controller"))))
                .andExpect(jsonPath("$.paths['/fundraiser/evidences/uploads'].post.requestBody.content['multipart/form-data'].schema.properties.files.type").value("array"))
                .andExpect(jsonPath("$.paths['/fundraiser/evidences/uploads'].post.requestBody.content['multipart/form-data'].schema.properties.files.items.format").value("binary"));
    }

    @Test void uploadPhotoAndInvoice() throws Exception {
        var principal = new CustomUserDetails(NguoiDung.builder().maNguoiDung(7L)
                .vaiTro(VaiTro.builder().tenVaiTro(TenVaiTro.CANBO).build()).build());
        var photo = new MockMultipartFile("files","a.jpg","image/jpeg",new byte[]{1});
        var invoice = new MockMultipartFile("files","b.pdf","application/pdf",new byte[]{2});
        when(service.uploadEvidence(7L, photo, null, 9L, "HINHANH", "a.jpg"))
                .thenReturn(FundraiserEvidenceResponse.builder().maMinhChung(1L).build());
        when(service.uploadEvidence(7L, invoice, null, 9L, "HOADON", "b.pdf"))
                .thenThrow(new AppException(ErrorCode.INVALID_KEY));
        mvc.perform(multipart("/fundraiser/evidences/uploads").file(photo).file(invoice)
                        .param("madotphanbo","9").with(user(principal)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result[0].evidence.maMinhChung").value(1))
                .andExpect(jsonPath("$.result[1].saved").value(false));
    }

    @Test void acceptsTwoFilesWithExplicitTypes() throws Exception {
        var principal = new CustomUserDetails(NguoiDung.builder().maNguoiDung(7L)
                .vaiTro(VaiTro.builder().tenVaiTro(TenVaiTro.CANBO).build()).build());
        var a = new MockMultipartFile("files", "a.jpg", "image/jpeg", new byte[]{1});
        var b = new MockMultipartFile("files", "b.jpg", "image/jpeg", new byte[]{2});
        when(service.uploadEvidence(7L, a, 4L, 9L, "HINHANH", "a.jpg"))
                .thenReturn(FundraiserEvidenceResponse.builder().maMinhChung(11L).build());
        when(service.uploadEvidence(7L, b, 4L, 9L, "HOADON", "b.jpg"))
                .thenReturn(FundraiserEvidenceResponse.builder().maMinhChung(12L).build());
        mvc.perform(multipart("/fundraiser/evidences/uploads").file(a).file(b)
                        .param("mabaitaitro","4").param("madotphanbo","9")
                        .param("loaitailieu","HINHANH,HOADON").with(user(principal)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result[0].evidence.maMinhChung").value(11))
                .andExpect(jsonPath("$.result[1].evidence.maMinhChung").value(12));
    }
}
