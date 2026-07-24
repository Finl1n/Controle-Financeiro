package com.financas.dto;

import com.financas.domain.TransactionNature;

public record CategoryResponse(
        Long id,
        String name,
        TransactionNature nature,
        String color
) {
}
