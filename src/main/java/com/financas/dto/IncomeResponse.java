package com.financas.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record IncomeResponse(
        Long id,
        String description,
        BigDecimal amount,
        LocalDate date,
        Long categoryId,
        String categoryName,
        String source
) {
}
