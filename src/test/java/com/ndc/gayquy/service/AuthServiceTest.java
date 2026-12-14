package com.ndc.gayquy.service;

import com.ndc.gayquy.common.enums.TenVaiTro;
import com.ndc.gayquy.common.enums.TrangThaiNguoiDung;
import com.ndc.gayquy.common.exception.AppException;
import com.ndc.gayquy.common.exception.ErrorCode;
import com.ndc.gayquy.dto.guest.AuthResponse;
import com.ndc.gayquy.dto.guest.LoginRequest;
import com.ndc.gayquy.dto.guest.RegisterRequest;
import com.ndc.gayquy.entity.NguoiDung;
import com.ndc.gayquy.entity.VaiTro;
import com.ndc.gayquy.repository.NguoiDungRepository;
import com.ndc.gayquy.repository.VaiTroRepository;
import com.ndc.gayquy.security.CustomUserDetails;
import com.ndc.gayquy.security.JwtTokenProvider;
import com.ndc.gayquy.service.guest.AuthService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private NguoiDungRepository nguoiDungRepository;

    @Mock
    private VaiTroRepository vaiTroRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @InjectMocks
    private AuthService authService;

    @Test
    void testRegisterSuccess() {
        RegisterRequest request = new RegisterRequest();
        request.setHoTen("Nguyễn Văn A");
        request.setEmail("vana@example.com");
        request.setSdt("0905123456");
        request.setMatKhau("123456");

        VaiTro role = VaiTro.builder().maVaiTro(4L).tenVaiTro(TenVaiTro.NHATAITRO).build();

        when(nguoiDungRepository.existsByEmail("vana@example.com")).thenReturn(false);
        when(nguoiDungRepository.existsByTenDangNhap("vana@example.com")).thenReturn(false);
        when(vaiTroRepository.findByTenVaiTro(TenVaiTro.NHATAITRO)).thenReturn(Optional.of(role));
        when(passwordEncoder.encode("123456")).thenReturn("hashed_password");

        NguoiDung saved = NguoiDung.builder()
                .maNguoiDung(10L)
                .hoTen(request.getHoTen())
                .email("vana@example.com")
                .tenDangNhap("vana@example.com")
                .sdt(request.getSdt())
                .vaiTro(role)
                .trangThai(TrangThaiNguoiDung.HOATDONG)
                .build();

        when(nguoiDungRepository.save(any(NguoiDung.class))).thenReturn(saved);
        when(jwtTokenProvider.generateTokenFromUserDetails(any(CustomUserDetails.class))).thenReturn("mock_token");

        AuthResponse response = authService.register(request);

        assertNotNull(response);
        assertEquals("mock_token", response.getToken());
        assertEquals("vana@example.com", response.getEmail());
        assertEquals(10L, response.getMaNguoiDung());
    }

    @Test
    void testRegisterDuplicateEmailThrowsException() {
        RegisterRequest request = new RegisterRequest();
        request.setHoTen("Nguyễn Văn A");
        request.setEmail("vana@example.com");
        request.setSdt("0905123456");
        request.setMatKhau("123456");

        when(nguoiDungRepository.existsByEmail("vana@example.com")).thenReturn(true);

        AppException ex = assertThrows(AppException.class, () -> authService.register(request));
        assertEquals(ErrorCode.USER_EXISTED, ex.getErrorCode());
    }

    @Test
    void testLoginInvalidCredentialsThrowsException() {
        LoginRequest request = new LoginRequest();
        request.setUsernameOrEmail("admin");
        request.setMatKhau("wrong_pass");

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("Invalid"));

        AppException ex = assertThrows(AppException.class, () -> authService.login(request));
        assertEquals(ErrorCode.INVALID_CREDENTIALS, ex.getErrorCode());
    }
}
