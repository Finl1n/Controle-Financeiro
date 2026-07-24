package com.financas.service;

import com.financas.domain.Expense;
import com.financas.domain.TransactionNature;
import com.financas.dto.ExpenseRequest;
import com.financas.exception.BadRequestException;
import com.financas.exception.ResourceNotFoundException;
import com.financas.repository.ExpenseRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.time.YearMonth;

@Service
public class ExpenseService {

    private final ExpenseRepository expenseRepository;
    private final CategoryService categoryService;

    public ExpenseService(ExpenseRepository expenseRepository, CategoryService categoryService) {
        this.expenseRepository = expenseRepository;
        this.categoryService = categoryService;
    }

    public List<Expense> findAll() {
        return expenseRepository.findAll().stream()
                .sorted((left, right) -> right.getDate().compareTo(left.getDate()) != 0
                        ? right.getDate().compareTo(left.getDate())
                        : right.getId().compareTo(left.getId()))
                .toList();
    }

    public List<Expense> findByMonth(int year, int month) {
        var monthStart = YearMonth.of(year, month).atDay(1);
        var monthEnd = YearMonth.of(year, month).atEndOfMonth();
        return expenseRepository.findByDateBetweenOrderByDateDescIdDesc(monthStart, monthEnd);
    }

    public List<Expense> findRecent(int limit) {
        return expenseRepository.findTop5ByOrderByDateDescIdDesc().stream().limit(limit).toList();
    }

    public List<Expense> findFiltered(java.time.LocalDate startDate, java.time.LocalDate endDate, Long categoryId, String search, Boolean recurring) {
        return findAll().stream()
                .filter(expense -> startDate == null || !expense.getDate().isBefore(startDate))
                .filter(expense -> endDate == null || !expense.getDate().isAfter(endDate))
                .filter(expense -> categoryId == null || categoryId.equals(expense.getCategoryId()))
                .filter(expense -> recurring == null || expense.isRecurring() == recurring)
                .filter(expense -> search == null || search.isBlank() || containsText(expense, search))
                .toList();
    }

    public Expense findById(Long id) {
        return expenseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Despesa não encontrada: " + id));
    }

    public Expense create(ExpenseRequest request) {
        var category = categoryService.findById(request.categoryId());
        if (category.getNature() != TransactionNature.DESPESA) {
            throw new BadRequestException("A categoria informada não é do tipo despesa.");
        }
        return expenseRepository.save(new Expense(request.description(), request.amount(), request.date(), request.categoryId(), request.paymentMethod(), Boolean.TRUE.equals(request.recurring())));
    }

    public Expense update(Long id, ExpenseRequest request) {
        var expense = findById(id);
        var category = categoryService.findById(request.categoryId());
        if (category.getNature() != TransactionNature.DESPESA) {
            throw new BadRequestException("A categoria informada não é do tipo despesa.");
        }
        expense.setDescription(request.description());
        expense.setAmount(request.amount());
        expense.setDate(request.date());
        expense.setCategoryId(request.categoryId());
        expense.setPaymentMethod(request.paymentMethod());
        expense.setRecurring(Boolean.TRUE.equals(request.recurring()));
        return expenseRepository.save(expense);
    }

    public void delete(Long id) {
        if (!expenseRepository.existsById(id)) {
            throw new ResourceNotFoundException("Despesa não encontrada: " + id);
        }
        expenseRepository.deleteById(id);
    }

    private boolean containsText(Expense expense, String search) {
        var normalized = search.toLowerCase();
        return safeContains(expense.getDescription(), normalized)
                || safeContains(expense.getPaymentMethod(), normalized);
    }

    private boolean safeContains(String value, String search) {
        return value != null && value.toLowerCase().contains(search);
    }
}
