package com.financas.dto;

import java.math.BigDecimal;
import java.util.List;

public record MonthlyReportResponse(
        String month,
        BigDecimal totalRevenue,
        BigDecimal totalExpense,
        BigDecimal balance,
        List<CategorySummaryResponse> revenueByCategory,
        List<CategorySummaryResponse> expenseByCategory,
        List<GoalResponse> goals
) {
}
