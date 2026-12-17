package com.ndc.gayquy.dto.guest;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;
import org.springframework.data.domain.Page;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PageCustomResponse<T> {

    private List<T> items;
    private int currentPage;
    private int pageSize;
    private long totalElements;
    private int totalPages;
    private boolean isLast;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private BigDecimal totalAmount;

    public static <T> PageCustomResponse<T> from(Page<T> page) {
        return PageCustomResponse.<T>builder()
                .items(page.getContent())
                .currentPage(page.getNumber())
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .isLast(page.isLast())
                .build();
    }
}
