package com.ndc.gayquy.service.admin;

import com.ndc.gayquy.dto.admin.RoleResponse;
import com.ndc.gayquy.entity.VaiTro;
import com.ndc.gayquy.repository.VaiTroRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service("adminRoleService")
@RequiredArgsConstructor
public class RoleService {

    private final VaiTroRepository vaiTroRepository;

    /**
     * Lấy danh sách toàn bộ các vai trò trong hệ thống
     */
    @Transactional(readOnly = true)
    public List<RoleResponse> getAllRoles() {
        return vaiTroRepository.findAll().stream()
                .map(this::mapToRoleResponse)
                .collect(Collectors.toList());
    }

    private RoleResponse mapToRoleResponse(VaiTro vt) {
        return RoleResponse.builder()
                .maVaiTro(vt.getMaVaiTro())
                .tenVaiTro(vt.getTenVaiTro())
                .moTa(vt.getMoTa())
                .build();
    }
}
