package com.financas.dto;

import java.math.BigDecimal;
import java.util.List;

public record DashboardSummaryResponse(
        String month,
        BigDecimal totalRevenue,
        BigDecimal totalExpense,
        BigDecimal balance,
        BigDecimal savingsRate,
        List<MonthlyMetricResponse> monthlyHistory,
        List<CategorySummaryResponse> topCategories,
        List<IncomeResponse> recentIncomes,
        List<ExpenseResponse> recentExpenses,
        List<GoalResponse> goals
) {
}
