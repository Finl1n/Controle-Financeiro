package com.financas.config;

import com.financas.domain.GoalStatus;
import com.financas.domain.TransactionNature;
import com.financas.dto.CategoryRequest;
import com.financas.dto.ExpenseRequest;
import com.financas.dto.GoalRequest;
import com.financas.dto.IncomeRequest;
import com.financas.service.AppUserService;
import com.financas.service.CategoryService;
import com.financas.service.ExpenseService;
import com.financas.service.GoalService;
import com.financas.service.IncomeService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;

@Component
public class DataSeeder implements ApplicationRunner {

    private final CategoryService categoryService;
    private final IncomeService incomeService;
    private final ExpenseService expenseService;
    private final GoalService goalService;
    private final AppUserService appUserService;

    public DataSeeder(CategoryService categoryService, IncomeService incomeService, ExpenseService expenseService, GoalService goalService, AppUserService appUserService) {
        this.categoryService = categoryService;
        this.incomeService = incomeService;
        this.expenseService = expenseService;
        this.goalService = goalService;
        this.appUserService = appUserService;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            appUserService.register("admin", "admin123", "ADMIN");
        } catch (Exception ignored) {
            // user already exists
        }

        if (!categoryService.findAll().isEmpty()) {
            return;
        }

        var salario = categoryService.create(new CategoryRequest("Salario", TransactionNature.RECEITA, "#16a34a"));
        var freelas = categoryService.create(new CategoryRequest("Freelas", TransactionNature.RECEITA, "#22c55e"));
        var moradia = categoryService.create(new CategoryRequest("Moradia", TransactionNature.DESPESA, "#dc2626"));
        var alimentacao = categoryService.create(new CategoryRequest("Alimentacao", TransactionNature.DESPESA, "#f97316"));
        var transporte = categoryService.create(new CategoryRequest("Transporte", TransactionNature.DESPESA, "#0ea5e9"));

        var currentMonth = YearMonth.now();
        seedMonthlyData(currentMonth.minusMonths(5), salario.getId(), freelas.getId(), moradia.getId(), alimentacao.getId(), transporte.getId(),
                new BigDecimal("7200.00"), new BigDecimal("1900.00"), new BigDecimal("1650.00"), new BigDecimal("780.00"), new BigDecimal("280.00"));
        seedMonthlyData(currentMonth.minusMonths(4), salario.getId(), freelas.getId(), moradia.getId(), alimentacao.getId(), transporte.getId(),
                new BigDecimal("7600.00"), new BigDecimal("2100.00"), new BigDecimal("1700.00"), new BigDecimal("840.00"), new BigDecimal("320.00"));
        seedMonthlyData(currentMonth.minusMonths(3), salario.getId(), freelas.getId(), moradia.getId(), alimentacao.getId(), transporte.getId(),
                new BigDecimal("8000.00"), new BigDecimal("2250.00"), new BigDecimal("1750.00"), new BigDecimal("890.00"), new BigDecimal("300.00"));
        seedMonthlyData(currentMonth.minusMonths(2), salario.getId(), freelas.getId(), moradia.getId(), alimentacao.getId(), transporte.getId(),
                new BigDecimal("8400.00"), new BigDecimal("2350.00"), new BigDecimal("1780.00"), new BigDecimal("910.00"), new BigDecimal("330.00"));
        seedMonthlyData(currentMonth.minusMonths(1), salario.getId(), freelas.getId(), moradia.getId(), alimentacao.getId(), transporte.getId(),
                new BigDecimal("8600.00"), new BigDecimal("2600.00"), new BigDecimal("1820.00"), new BigDecimal("940.00"), new BigDecimal("340.00"));
        seedMonthlyData(currentMonth, salario.getId(), freelas.getId(), moradia.getId(), alimentacao.getId(), transporte.getId(),
                new BigDecimal("8500.00"), new BigDecimal("2400.00"), new BigDecimal("1800.00"), new BigDecimal("920.30"), new BigDecimal("310.90"));

        goalService.create(new GoalRequest("Reserva de emergencia", new BigDecimal("15000.00"), new BigDecimal("6200.00"), LocalDate.now().plusMonths(8), GoalStatus.ATIVA, "Meta para 6 meses de custo fixo"));
        goalService.create(new GoalRequest("Viagem", new BigDecimal("8000.00"), new BigDecimal("2300.00"), LocalDate.now().plusMonths(5), GoalStatus.ATIVA, "Planejamento 2026"));
    }

    private void seedMonthlyData(YearMonth month,
                                 Long salaryCategoryId,
                                 Long freelasCategoryId,
                                 Long moradiaCategoryId,
                                 Long alimentacaoCategoryId,
                                 Long transporteCategoryId,
                                 BigDecimal salaryAmount,
                                 BigDecimal freelanceAmount,
                                 BigDecimal moradiaAmount,
                                 BigDecimal alimentacaoAmount,
                                 BigDecimal transporteAmount) {
        incomeService.create(new IncomeRequest("Pagamento mensal", salaryAmount, month.atDay(Math.min(5, month.lengthOfMonth())), salaryCategoryId, "Empresa Alfa"));
        incomeService.create(new IncomeRequest("Projeto site institucional", freelanceAmount, month.atDay(Math.min(16, month.lengthOfMonth())), freelasCategoryId, "Cliente Beta"));

        expenseService.create(new ExpenseRequest("Aluguel", moradiaAmount, month.atDay(Math.min(6, month.lengthOfMonth())), moradiaCategoryId, "Transferencia", false));
        expenseService.create(new ExpenseRequest("Supermercado", alimentacaoAmount, month.atDay(Math.min(8, month.lengthOfMonth())), alimentacaoCategoryId, "Cartao", false));
        expenseService.create(new ExpenseRequest("Combustivel", transporteAmount, month.atDay(Math.min(11, month.lengthOfMonth())), transporteCategoryId, "PIX", false));
    }
}
