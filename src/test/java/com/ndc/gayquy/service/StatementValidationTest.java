package com.ndc.gayquy.service;

import com.ndc.gayquy.service.guest.StatementService;
import com.ndc.gayquy.common.exception.AppException;
import com.ndc.gayquy.dto.fundraiser.*;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class StatementValidationTest {
    @Test void bounds() {
        assertThrows(AppException.class, () -> StatementService.validateFilters(-1, 10, null, null));
        assertThrows(AppException.class, () -> StatementService.validateFilters(0, 101, null, null));
        StatementService.validateFilters(0, 100, null, null);
    }

    @Test void moneyAndNullRows() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var v = factory.getValidator();
            for (String amount : new String[]{"10000000000000", "1000.001"}) {
                assertFalse(v.validateValue(DistributionDetailItemRequest.class, "soTien",
                        new java.math.BigDecimal(amount)).isEmpty());
            }
            assertTrue(v.validateValue(DistributionDetailItemRequest.class, "soTien",
                    new java.math.BigDecimal("9999999999999.99")).isEmpty());
            assertFalse(v.validateValue(CreateDistributionRequest.class, "chiTietPhanBo",
                    java.util.Collections.singletonList(null)).isEmpty());
        }
    }
}
