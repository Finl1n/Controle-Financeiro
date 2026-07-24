package com.financas.dto;

import com.financas.domain.GoalStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

public record GoalResponse(
        Long id,
        String name,
        BigDecimal targetAmount,
        BigDecimal currentAmount,
        LocalDate deadline,
        GoalStatus status,
        String notes,
        BigDecimal progressPercent
) {
}
