package com.ndc.gayquy.service;

import com.ndc.gayquy.common.enums.TenVaiTro;
import com.ndc.gayquy.common.enums.TrangThaiNguoiDung;
import com.ndc.gayquy.common.exception.AppException;
import com.ndc.gayquy.common.exception.ErrorCode;
import com.ndc.gayquy.dto.admin.CreateUserRequest;
import com.ndc.gayquy.dto.admin.UpdateUserRequest;
import com.ndc.gayquy.dto.admin.UserResponse;
import com.ndc.gayquy.entity.NguoiDung;
import com.ndc.gayquy.entity.VaiTro;
import com.ndc.gayquy.repository.NguoiDungRepository;
import com.ndc.gayquy.repository.VaiTroRepository;
import com.ndc.gayquy.service.admin.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private NguoiDungRepository nguoiDungRepository;

    @Mock
    private VaiTroRepository vaiTroRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    @Test
    void testCreateUserSuccess() {
        CreateUserRequest request = new CreateUserRequest();
        request.setTenDangNhap("canbo_moi");
        request.setMatKhau("123456");
        request.setHoTen("Cán Bộ Mới");
        request.setEmail("canbomoi@ndc.edu.vn");
        request.setSdt("0905111333");
        request.setMaVaiTro(3L);
        request.setTrangThai("HOATDONG");

        VaiTro role = VaiTro.builder().maVaiTro(3L).tenVaiTro(TenVaiTro.CANBO).build();

        when(nguoiDungRepository.existsByTenDangNhap("canbo_moi")).thenReturn(false);
        when(nguoiDungRepository.existsByEmail("canbomoi@ndc.edu.vn")).thenReturn(false);
        when(vaiTroRepository.findById(3L)).thenReturn(Optional.of(role));
        when(passwordEncoder.encode("123456")).thenReturn("encoded_pass");

        when(nguoiDungRepository.save(any(NguoiDung.class))).thenAnswer(i -> {
            NguoiDung u = i.getArgument(0);
            u.setMaNguoiDung(99L);
            return u;
        });

        UserResponse response = userService.createUser(request);

        assertNotNull(response);
        assertEquals(99L, response.getMaNguoiDung());
        assertEquals("canbo_moi", response.getTenDangNhap());
        assertEquals(TrangThaiNguoiDung.HOATDONG, response.getTrangThai());
    }

    @Test
    void testCreateUserDuplicateUsernameThrowsException() {
        CreateUserRequest request = new CreateUserRequest();
        request.setTenDangNhap("admin");

        when(nguoiDungRepository.existsByTenDangNhap("admin")).thenReturn(true);

        AppException ex = assertThrows(AppException.class, () -> userService.createUser(request));
        assertEquals(ErrorCode.USER_EXISTED, ex.getErrorCode());
    }

    @Test
    void testPartialUpdateUserSuccess() {
        Long userId = 1L;
        NguoiDung existing = NguoiDung.builder()
                .maNguoiDung(userId)
                .hoTen("Tên Cũ")
                .sdt("0905111222")
                .email("old@ndc.edu.vn")
                .trangThai(TrangThaiNguoiDung.HOATDONG)
                .build();

        when(nguoiDungRepository.findById(userId)).thenReturn(Optional.of(existing));
        when(nguoiDungRepository.save(any(NguoiDung.class))).thenAnswer(i -> i.getArgument(0));

        UpdateUserRequest updateReq = new UpdateUserRequest();
        updateReq.setHoTen("Tên Mới"); // chỉ update họ tên, các trường khác null
        updateReq.setTrangThai("KHOA"); // khóa tài khoản

        UserResponse response = userService.updateUser(userId, updateReq);

        assertNotNull(response);
        assertEquals("Tên Mới", response.getHoTen());
        assertEquals("0905111222", response.getSdt()); // giữ nguyên
        assertEquals("old@ndc.edu.vn", response.getEmail()); // giữ nguyên
        assertEquals(TrangThaiNguoiDung.KHOA, response.getTrangThai()); // đã khóa
    }
}
