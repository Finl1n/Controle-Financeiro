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

        var salario = categoryService.create(new CategoryRequest("Salário", TransactionNature.RECEITA, "#16a34a"));
        var freelas = categoryService.create(new CategoryRequest("Freelas", TransactionNature.RECEITA, "#22c55e"));
        var moradia = categoryService.create(new CategoryRequest("Moradia", TransactionNature.DESPESA, "#dc2626"));
        var alimentacao = categoryService.create(new CategoryRequest("Alimentação", TransactionNature.DESPESA, "#f97316"));
        var transporte = categoryService.create(new CategoryRequest("Transporte", TransactionNature.DESPESA, "#0ea5e9"));

        var currentMonth = YearMonth.now();
        incomeService.create(new IncomeRequest("Pagamento mensal", new BigDecimal("8500.00"), currentMonth.atDay(Math.min(5, currentMonth.lengthOfMonth())), salario.getId(), "Empresa Alfa"));
        incomeService.create(new IncomeRequest("Projeto site institucional", new BigDecimal("2400.00"), currentMonth.atDay(Math.min(16, currentMonth.lengthOfMonth())), freelas.getId(), "Cliente Beta"));

        expenseService.create(new ExpenseRequest("Aluguel", new BigDecimal("1800.00"), currentMonth.atDay(Math.min(6, currentMonth.lengthOfMonth())), moradia.getId(), "Transferência", false));
        expenseService.create(new ExpenseRequest("Supermercado", new BigDecimal("920.30"), currentMonth.atDay(Math.min(8, currentMonth.lengthOfMonth())), alimentacao.getId(), "Cartão", false));
        expenseService.create(new ExpenseRequest("Combustível", new BigDecimal("310.90"), currentMonth.atDay(Math.min(11, currentMonth.lengthOfMonth())), transporte.getId(), "PIX", false));

        goalService.create(new GoalRequest("Reserva de emergência", new BigDecimal("15000.00"), new BigDecimal("6200.00"), LocalDate.now().plusMonths(8), GoalStatus.ATIVA, "Meta para 6 meses de custo fixo"));
        goalService.create(new GoalRequest("Viagem", new BigDecimal("8000.00"), new BigDecimal("2300.00"), LocalDate.now().plusMonths(5), GoalStatus.ATIVA, "Planejamento 2026"));
    }
}
