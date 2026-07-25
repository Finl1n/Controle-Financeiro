package com.financas.service;

import com.financas.domain.Goal;
import com.financas.dto.CategorySummaryResponse;
import com.financas.dto.GoalResponse;
import com.financas.dto.MonthlyMetricResponse;
import com.financas.dto.MonthlyReportResponse;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ReportService {

    private final IncomeService incomeService;
    private final ExpenseService expenseService;
    private final CategoryService categoryService;
    private final GoalService goalService;

    public ReportService(IncomeService incomeService, ExpenseService expenseService, CategoryService categoryService, GoalService goalService) {
        this.incomeService = incomeService;
        this.expenseService = expenseService;
        this.categoryService = categoryService;
        this.goalService = goalService;
    }

    public MonthlyReportResponse generateMonthlyReport(YearMonth month) {
        return generateMonthlyReport(month, null);
    }

    public MonthlyReportResponse generateMonthlyReport(YearMonth month, Long categoryId) {
        var incomes = incomeService.findByMonth(month.getYear(), month.getMonthValue()).stream()
                .filter(income -> categoryId == null || categoryId.equals(income.getCategoryId()))
                .toList();
        var expenses = expenseService.findByMonth(month.getYear(), month.getMonthValue()).stream()
                .filter(expense -> categoryId == null || categoryId.equals(expense.getCategoryId()))
                .toList();

        var totalRevenue = incomes.stream()
                .map(income -> income.getAmount() == null ? BigDecimal.ZERO : income.getAmount())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        var totalExpense = expenses.stream()
                .map(expense -> expense.getAmount() == null ? BigDecimal.ZERO : expense.getAmount())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        var revenueByCategory = incomes.stream()
                .collect(Collectors.groupingBy(
                        income -> categoryService.findById(income.getCategoryId()),
                        Collectors.mapping(income -> income.getAmount() == null ? BigDecimal.ZERO : income.getAmount(), Collectors.reducing(BigDecimal.ZERO, BigDecimal::add))
                ))
                .entrySet().stream()
                .map(entry -> new CategorySummaryResponse(entry.getKey().getName(), entry.getValue(), entry.getKey().getColor()))
                .sorted(Comparator.comparing(CategorySummaryResponse::amount).reversed())
                .toList();

        var expenseByCategory = expenses.stream()
                .collect(Collectors.groupingBy(
                        expense -> categoryService.findById(expense.getCategoryId()),
                        Collectors.mapping(expense -> expense.getAmount() == null ? BigDecimal.ZERO : expense.getAmount(), Collectors.reducing(BigDecimal.ZERO, BigDecimal::add))
                ))
                .entrySet().stream()
                .map(entry -> new CategorySummaryResponse(entry.getKey().getName(), entry.getValue(), entry.getKey().getColor()))
                .sorted(Comparator.comparing(CategorySummaryResponse::amount).reversed())
                .toList();

        var goalResponses = goalService.findAll().stream()
                .map(this::toGoalResponse)
                .toList();

        return new MonthlyReportResponse(
                month.toString(),
                totalRevenue,
                totalExpense,
                totalRevenue.subtract(totalExpense),
                revenueByCategory,
                expenseByCategory,
                goalResponses
        );
    }

    public List<MonthlyMetricResponse> buildHistory(YearMonth endMonth, int monthsBack) {
        return java.util.stream.IntStream.range(0, Math.max(0, monthsBack))
                .mapToObj(offset -> endMonth.minusMonths(Math.max(0, monthsBack - 1) - offset))
                .map(month -> {
                    var report = generateMonthlyReport(month);
                    return new MonthlyMetricResponse(month.toString(), report.totalRevenue(), report.totalExpense(), report.balance());
                })
                .toList();
    }

    public GoalResponse toGoalResponse(Goal goal) {
        var progress = BigDecimal.ZERO;
        if (goal.getTargetAmount() != null && goal.getTargetAmount().compareTo(BigDecimal.ZERO) > 0 && goal.getCurrentAmount() != null) {
            progress = goal.getCurrentAmount()
                    .multiply(BigDecimal.valueOf(100))
                    .divide(goal.getTargetAmount(), 2, RoundingMode.HALF_UP);
        }
        return new GoalResponse(goal.getId(), goal.getName(), goal.getTargetAmount(), goal.getCurrentAmount(), goal.getDeadline(), goal.getStatus(), goal.getNotes(), progress);
    }

    public List<CategorySummaryResponse> topCategoriesForMonth(YearMonth month, int limit) {
        var report = generateMonthlyReport(month);
        return report.expenseByCategory().stream()
                .sorted(Comparator.comparing(CategorySummaryResponse::amount).reversed())
                .limit(limit)
                .toList();
    }

    public List<CategorySummaryResponse> topCategoriesForMonth(YearMonth month, Long categoryId, int limit) {
        var report = generateMonthlyReport(month, categoryId);
        return report.expenseByCategory().stream()
                .sorted(Comparator.comparing(CategorySummaryResponse::amount).reversed())
                .limit(limit)
                .toList();
    }

    public BigDecimal calculateSavingsRate(YearMonth month) {
        var report = generateMonthlyReport(month);
        if (report.totalRevenue().compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        return report.balance()
                .multiply(BigDecimal.valueOf(100))
                .divide(report.totalRevenue(), 2, RoundingMode.HALF_UP);
    }

    public BigDecimal calculateSavingsRate(YearMonth month, Long categoryId) {
        var report = generateMonthlyReport(month, categoryId);
        if (report.totalRevenue().compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        return report.balance()
                .multiply(BigDecimal.valueOf(100))
                .divide(report.totalRevenue(), 2, RoundingMode.HALF_UP);
    }
}
