package com.financas.dto;

import java.math.BigDecimal;

public record MonthlyMetricResponse(
        String month,
        BigDecimal revenue,
        BigDecimal expense,
        BigDecimal balance
) {
}
