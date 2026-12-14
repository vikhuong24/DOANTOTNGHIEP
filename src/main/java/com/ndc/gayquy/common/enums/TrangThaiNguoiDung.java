package com.ndc.gayquy.common.enums;

public enum TrangThaiNguoiDung {
    HOATDONG,
    KHOA;

    public static TrangThaiNguoiDung from(String value) {
        if (value == null || value.isBlank()) {
            return HOATDONG;
        }
        String clean = value.trim().toUpperCase().replace("_", "").replace("-", "");
        for (TrangThaiNguoiDung item : values()) {
            if (item.name().equalsIgnoreCase(clean)) {
                return item;
            }
        }
        if (clean.contains("KHOA") || clean.contains("LOCK")) return KHOA;
        return HOATDONG;
    }
}
