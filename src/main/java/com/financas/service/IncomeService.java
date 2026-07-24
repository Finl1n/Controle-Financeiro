package com.financas.service;

import com.financas.domain.Income;
import com.financas.domain.TransactionNature;
import com.financas.dto.IncomeRequest;
import com.financas.exception.BadRequestException;
import com.financas.exception.ResourceNotFoundException;
import com.financas.repository.IncomeRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.time.LocalDate;
import java.time.YearMonth;

@Service
public class IncomeService {

    private final IncomeRepository incomeRepository;
    private final CategoryService categoryService;

    public IncomeService(IncomeRepository incomeRepository, CategoryService categoryService) {
        this.incomeRepository = incomeRepository;
        this.categoryService = categoryService;
    }

    public List<Income> findAll() {
        return incomeRepository.findAll().stream()
                .sorted((left, right) -> right.getDate().compareTo(left.getDate()) != 0
                        ? right.getDate().compareTo(left.getDate())
                        : right.getId().compareTo(left.getId()))
                .toList();
    }

    public List<Income> findByMonth(int year, int month) {
        var monthStart = YearMonth.of(year, month).atDay(1);
        var monthEnd = YearMonth.of(year, month).atEndOfMonth();
        return incomeRepository.findByDateBetweenOrderByDateDescIdDesc(monthStart, monthEnd);
    }

    public List<Income> findRecent(int limit) {
        return incomeRepository.findTop5ByOrderByDateDescIdDesc().stream().limit(limit).toList();
    }

    public List<Income> findFiltered(LocalDate startDate, LocalDate endDate, Long categoryId, String search) {
        return findAll().stream()
                .filter(income -> startDate == null || !income.getDate().isBefore(startDate))
                .filter(income -> endDate == null || !income.getDate().isAfter(endDate))
                .filter(income -> categoryId == null || categoryId.equals(income.getCategoryId()))
                .filter(income -> search == null || search.isBlank() || containsText(income, search))
                .toList();
    }

    public Income findById(Long id) {
        return incomeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Receita não encontrada: " + id));
    }

    public Income create(IncomeRequest request) {
        var category = categoryService.findById(request.categoryId());
        if (category.getNature() != TransactionNature.RECEITA) {
            throw new BadRequestException("A categoria informada não é do tipo receita.");
        }
        return incomeRepository.save(new Income(request.description(), request.amount(), request.date(), request.categoryId(), request.source()));
    }

    public Income update(Long id, IncomeRequest request) {
        var income = findById(id);
        var category = categoryService.findById(request.categoryId());
        if (category.getNature() != TransactionNature.RECEITA) {
            throw new BadRequestException("A categoria informada não é do tipo receita.");
        }
        income.setDescription(request.description());
        income.setAmount(request.amount());
        income.setDate(request.date());
        income.setCategoryId(request.categoryId());
        income.setSource(request.source());
        return incomeRepository.save(income);
    }

    public void delete(Long id) {
        if (!incomeRepository.existsById(id)) {
            throw new ResourceNotFoundException("Receita não encontrada: " + id);
        }
        incomeRepository.deleteById(id);
    }

    private boolean containsText(Income income, String search) {
        var normalized = search.toLowerCase();
        return safeContains(income.getDescription(), normalized)
                || safeContains(income.getSource(), normalized);
    }

    private boolean safeContains(String value, String search) {
        return value != null && value.toLowerCase().contains(search);
    }
}
