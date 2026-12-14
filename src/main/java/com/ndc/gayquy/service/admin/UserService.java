package com.ndc.gayquy.service.admin;

import com.ndc.gayquy.common.enums.TrangThaiNguoiDung;
import com.ndc.gayquy.common.exception.AppException;
import com.ndc.gayquy.common.exception.ErrorCode;
import com.ndc.gayquy.dto.guest.PageCustomResponse;
import com.ndc.gayquy.dto.admin.CreateUserRequest;
import com.ndc.gayquy.dto.admin.UpdateUserRequest;
import com.ndc.gayquy.dto.admin.UserResponse;
import com.ndc.gayquy.entity.NguoiDung;
import com.ndc.gayquy.entity.VaiTro;
import com.ndc.gayquy.repository.NguoiDungRepository;
import com.ndc.gayquy.repository.VaiTroRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service("adminUserService")
@RequiredArgsConstructor
public class UserService {

    private final NguoiDungRepository nguoiDungRepository;
    private final VaiTroRepository vaiTroRepository;
    private final PasswordEncoder passwordEncoder;

    /**
     * 1.1 Lấy danh sách người dùng (tìm kiếm theo từ khóa họ tên, sđt, email, tên đăng nhập; lọc theo vai trò)
     */
    @Transactional(readOnly = true)
    public List<UserResponse> getUsers(String keyword, Long maVaiTro) {
        String search = (keyword != null && !keyword.isBlank()) ? keyword.trim() : null;
        List<NguoiDung> list = nguoiDungRepository.searchUsers(search, maVaiTro);
        return list.stream().map(this::mapToUserResponse).collect(Collectors.toList());
    }

    /**
     * 1.1b Lấy danh sách người dùng có phân trang
     */
    @Transactional(readOnly = true)
    public PageCustomResponse<UserResponse> getUsersPaged(String keyword, Long maVaiTro, Pageable pageable) {
        String search = (keyword != null && !keyword.isBlank()) ? keyword.trim() : null;
        Page<NguoiDung> page = nguoiDungRepository.searchUsersPage(search, maVaiTro, pageable);
        return PageCustomResponse.from(page.map(this::mapToUserResponse));
    }

    /**
     * 1.2 Xem chi tiết thông tin một người dùng
     */
    @Transactional(readOnly = true)
    public UserResponse getUserById(Long id) {
        NguoiDung user = nguoiDungRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));
        return mapToUserResponse(user);
    }

    /**
     * 1.3 Thêm mới người dùng
     */
    @Transactional
    public UserResponse createUser(CreateUserRequest request) {
        log.info("Admin tạo mới người dùng với username: {}", request.getTenDangNhap());

        String username = request.getTenDangNhap().trim();
        if (nguoiDungRepository.existsByTenDangNhap(username)) {
            throw new AppException(ErrorCode.USER_EXISTED, "Tên đăng nhập '" + username + "' đã được sử dụng!");
        }

        if (request.getEmail() != null && !request.getEmail().isBlank()) {
            String email = request.getEmail().trim();
            if (nguoiDungRepository.existsByEmail(email)) {
                throw new AppException(ErrorCode.USER_EXISTED, "Địa chỉ email '" + email + "' đã được sử dụng!");
            }
        }

        VaiTro vaiTro = vaiTroRepository.findById(request.getMaVaiTro())
                .orElseThrow(() -> new AppException(ErrorCode.ROLE_NOT_FOUND, "Không tìm thấy vai trò với mã: " + request.getMaVaiTro()));

        TrangThaiNguoiDung trangThai = TrangThaiNguoiDung.from(request.getTrangThai());

        NguoiDung user = NguoiDung.builder()
                .tenDangNhap(username)
                .matKhau(passwordEncoder.encode(request.getMatKhau()))
                .hoTen(request.getHoTen().trim())
                .sdt(request.getSdt() != null ? request.getSdt().trim() : null)
                .email(request.getEmail() != null ? request.getEmail().trim() : null)
                .diaChi(request.getDiaChi() != null ? request.getDiaChi().trim() : null)
                .vaiTro(vaiTro)
                .trangThai(trangThai)
                .build();

        NguoiDung saved = nguoiDungRepository.save(user);
        log.info("Tạo mới người dùng thành công với mã: #{}", saved.getMaNguoiDung());
        return mapToUserResponse(saved);
    }

    /**
     * 1.4 Cập nhật thông tin người dùng (Gộp cập nhật thông tin cá nhân, quyền mavaitro, trạng thái trangthai, mật khẩu)
     * Kiểm tra: trường nào khác null thì mới cập nhật trường đó, còn null thì giữ nguyên giá trị cũ.
     */
    @Transactional
    public UserResponse updateUser(Long id, UpdateUserRequest request) {
        log.info("Admin cập nhật thông tin người dùng #{}", id);

        NguoiDung user = nguoiDungRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        if (request.getHoTen() != null && !request.getHoTen().isBlank()) {
            user.setHoTen(request.getHoTen().trim());
        }

        if (request.getSdt() != null) {
            user.setSdt(request.getSdt().trim());
        }

        if (request.getEmail() != null && !request.getEmail().isBlank()) {
            String email = request.getEmail().trim();
            if (nguoiDungRepository.existsByEmailAndMaNguoiDungNot(email, id)) {
                throw new AppException(ErrorCode.USER_EXISTED, "Email '" + email + "' đã thuộc về người dùng khác!");
            }
            user.setEmail(email);
        }

        if (request.getDiaChi() != null) {
            user.setDiaChi(request.getDiaChi().trim());
        }

        if (request.getMaVaiTro() != null) {
            VaiTro vaiTro = vaiTroRepository.findById(request.getMaVaiTro())
                    .orElseThrow(() -> new AppException(ErrorCode.ROLE_NOT_FOUND, "Không tìm thấy vai trò với mã: " + request.getMaVaiTro()));
            user.setVaiTro(vaiTro);
        }

        if (request.getTrangThai() != null && !request.getTrangThai().isBlank()) {
            user.setTrangThai(TrangThaiNguoiDung.from(request.getTrangThai()));
        }

        if (request.getMatKhau() != null && !request.getMatKhau().isBlank()) {
            user.setMatKhau(passwordEncoder.encode(request.getMatKhau()));
        }

        NguoiDung saved = nguoiDungRepository.save(user);
        log.info("Cập nhật thông tin người dùng #{} thành công", saved.getMaNguoiDung());
        return mapToUserResponse(saved);
    }

    public UserResponse mapToUserResponse(NguoiDung u) {
        VaiTro vt = u.getVaiTro();
        return UserResponse.builder()
                .maNguoiDung(u.getMaNguoiDung())
                .tenDangNhap(u.getTenDangNhap())
                .hoTen(u.getHoTen())
                .sdt(u.getSdt())
                .email(u.getEmail())
                .diaChi(u.getDiaChi())
                .trangThai(u.getTrangThai())
                .maVaiTro(vt != null ? vt.getMaVaiTro() : null)
                .tenVaiTro(vt != null ? vt.getTenVaiTro() : null)
                .moTaVaiTro(vt != null ? vt.getMoTa() : null)
                .ngayTao(u.getNgayTao())
                .ngayCapNhat(u.getNgayCapNhat())
                .build();
    }
}
