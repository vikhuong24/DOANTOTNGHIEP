package com.ndc.gayquy.security;

import com.ndc.gayquy.entity.NguoiDung;
import com.ndc.gayquy.repository.NguoiDungRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final NguoiDungRepository nguoiDungRepository;

    @Override
    public UserDetails loadUserByUsername(String identifier) throws UsernameNotFoundException {
        if (identifier == null || identifier.isBlank()) {
            throw new UsernameNotFoundException("Tên đăng nhập hoặc email không được để trống!");
        }
        String trimmed = identifier.trim();
        // Cho phép TẤT CẢ mọi người dùng có thể đăng nhập bằng Email HOẶC Tên đăng nhập
        NguoiDung nguoiDung = nguoiDungRepository.findByTenDangNhapOrEmail(trimmed, trimmed)
                .orElseThrow(() -> new UsernameNotFoundException("Không tìm thấy tài khoản với tên đăng nhập hoặc email: " + trimmed));

        return new CustomUserDetails(nguoiDung);
    }
}
