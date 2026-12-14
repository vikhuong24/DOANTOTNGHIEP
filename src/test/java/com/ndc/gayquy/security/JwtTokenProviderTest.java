package com.ndc.gayquy.security;

import com.ndc.gayquy.common.enums.TenVaiTro;
import com.ndc.gayquy.common.enums.TrangThaiNguoiDung;
import com.ndc.gayquy.entity.NguoiDung;
import com.ndc.gayquy.entity.VaiTro;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

class JwtTokenProviderTest {

    private JwtTokenProvider jwtTokenProvider;

    @BeforeEach
    void setUp() {
        jwtTokenProvider = new JwtTokenProvider();
        ReflectionTestUtils.setField(jwtTokenProvider, "jwtSecret",
                "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970");
        ReflectionTestUtils.setField(jwtTokenProvider, "jwtExpirationMs", 86400000L);
    }

    @Test
    void testGenerateAndValidateToken() {
        VaiTro role = VaiTro.builder().maVaiTro(1L).tenVaiTro(TenVaiTro.ADMIN).build();
        NguoiDung user = NguoiDung.builder()
                .maNguoiDung(100L)
                .tenDangNhap("admin_test")
                .email("admin@test.com")
                .hoTen("Admin Test")
                .vaiTro(role)
                .trangThai(TrangThaiNguoiDung.HOATDONG)
                .build();

        CustomUserDetails userDetails = new CustomUserDetails(user);

        String token = jwtTokenProvider.generateTokenFromUserDetails(userDetails);

        assertNotNull(token);
        assertTrue(jwtTokenProvider.validateToken(token));
        assertEquals("admin@test.com", jwtTokenProvider.getUsernameFromToken(token));
        assertEquals(100L, jwtTokenProvider.getUserIdFromToken(token));
    }

    @Test
    void testValidateInvalidToken() {
        assertFalse(jwtTokenProvider.validateToken("invalid.token.here"));
    }
}
