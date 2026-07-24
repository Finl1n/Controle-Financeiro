package com.financas.dto;

import com.financas.domain.TransactionNature;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CategoryRequest(
        @NotBlank String name,
        @NotNull TransactionNature nature,
        String color
) {
}
