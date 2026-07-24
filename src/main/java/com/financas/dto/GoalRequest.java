package com.financas.dto;

import com.financas.domain.GoalStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.time.LocalDate;

public record GoalRequest(
        @NotBlank String name,
        @NotNull @PositiveOrZero BigDecimal targetAmount,
        @NotNull @PositiveOrZero BigDecimal currentAmount,
        @NotNull LocalDate deadline,
        @NotNull GoalStatus status,
        String notes
) {
}
