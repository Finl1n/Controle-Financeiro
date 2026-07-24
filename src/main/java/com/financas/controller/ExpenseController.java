package com.financas.controller;

import com.financas.dto.ExpenseRequest;
import com.financas.dto.ExpenseResponse;
import com.financas.service.CategoryService;
import com.financas.service.ExpenseService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@RestController
@RequestMapping("/api/expenses")
public class ExpenseController {

    private final ExpenseService expenseService;
    private final CategoryService categoryService;

    public ExpenseController(ExpenseService expenseService, CategoryService categoryService) {
        this.expenseService = expenseService;
        this.categoryService = categoryService;
    }

    @GetMapping
    public List<ExpenseResponse> list(
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM") YearMonth month,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Boolean recurring
    ) {
        if (month != null) {
            startDate = month.atDay(1);
            endDate = month.atEndOfMonth();
        }
        var expenses = expenseService.findFiltered(startDate, endDate, categoryId, search, recurring);
        return expenses.stream()
                .map(expense -> new ExpenseResponse(
                        expense.getId(),
                        expense.getDescription(),
                        expense.getAmount(),
                        expense.getDate(),
                        expense.getCategoryId(),
                        categoryService.findById(expense.getCategoryId()).getName(),
                        expense.getPaymentMethod(),
                        expense.isRecurring()
                ))
                .toList();
    }

    @PostMapping
    public ExpenseResponse create(@Valid @RequestBody ExpenseRequest request) {
        var expense = expenseService.create(request);
        return new ExpenseResponse(expense.getId(), expense.getDescription(), expense.getAmount(), expense.getDate(), expense.getCategoryId(), categoryService.findById(expense.getCategoryId()).getName(), expense.getPaymentMethod(), expense.isRecurring());
    }

    @PutMapping("/{id}")
    public ExpenseResponse update(@PathVariable Long id, @Valid @RequestBody ExpenseRequest request) {
        var expense = expenseService.update(id, request);
        return new ExpenseResponse(expense.getId(), expense.getDescription(), expense.getAmount(), expense.getDate(), expense.getCategoryId(), categoryService.findById(expense.getCategoryId()).getName(), expense.getPaymentMethod(), expense.isRecurring());
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        expenseService.delete(id);
    }
}
