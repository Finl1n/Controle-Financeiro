package com.financas.service;

import com.financas.dto.DashboardSummaryResponse;
import org.springframework.stereotype.Service;

import java.time.YearMonth;

@Service
public class DashboardService {

    private final ReportService reportService;
    private final IncomeService incomeService;
    private final ExpenseService expenseService;
    private final GoalService goalService;
    private final CategoryService categoryService;

    public DashboardService(ReportService reportService, IncomeService incomeService, ExpenseService expenseService, GoalService goalService, CategoryService categoryService) {
        this.reportService = reportService;
        this.incomeService = incomeService;
        this.expenseService = expenseService;
        this.goalService = goalService;
        this.categoryService = categoryService;
    }

    public DashboardSummaryResponse build(YearMonth month) {
        return build(month, null);
    }

    public DashboardSummaryResponse build(YearMonth month, Long categoryId) {
        var report = reportService.generateMonthlyReport(month, categoryId);
        return new DashboardSummaryResponse(
                month.toString(),
                report.totalRevenue(),
                report.totalExpense(),
                report.balance(),
                reportService.calculateSavingsRate(month, categoryId),
                reportService.buildHistory(month, 6),
                reportService.topCategoriesForMonth(month, categoryId, 5),
                incomeService.findFiltered(month.atDay(1), month.atEndOfMonth(), categoryId, null).stream().limit(5).map(income -> new com.financas.dto.IncomeResponse(
                        income.getId(),
                        income.getDescription(),
                        income.getAmount(),
                        income.getDate(),
                        income.getCategoryId(),
                        categoryService.findById(income.getCategoryId()).getName(),
                        income.getSource()
                )).toList(),
                expenseService.findFiltered(month.atDay(1), month.atEndOfMonth(), categoryId, null, null).stream().limit(5).map(expense -> new com.financas.dto.ExpenseResponse(
                        expense.getId(),
                        expense.getDescription(),
                        expense.getAmount(),
                        expense.getDate(),
                        expense.getCategoryId(),
                        categoryService.findById(expense.getCategoryId()).getName(),
                        expense.getPaymentMethod(),
                        expense.isRecurring()
                )).toList(),
                report.goals()
        );
    }
}
