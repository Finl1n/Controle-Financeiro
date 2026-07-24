package com.financas.controller;

import com.financas.dto.IncomeRequest;
import com.financas.dto.IncomeResponse;
import com.financas.service.CategoryService;
import com.financas.service.IncomeService;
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
@RequestMapping("/api/incomes")
public class IncomeController {

    private final IncomeService incomeService;
    private final CategoryService categoryService;

    public IncomeController(IncomeService incomeService, CategoryService categoryService) {
        this.incomeService = incomeService;
        this.categoryService = categoryService;
    }

    @GetMapping
    public List<IncomeResponse> list(
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM") YearMonth month,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String search
    ) {
        if (month != null) {
            startDate = month.atDay(1);
            endDate = month.atEndOfMonth();
        }
        var incomes = incomeService.findFiltered(startDate, endDate, categoryId, search);
        return incomes.stream()
                .map(income -> new IncomeResponse(
                        income.getId(),
                        income.getDescription(),
                        income.getAmount(),
                        income.getDate(),
                        income.getCategoryId(),
                        categoryService.findById(income.getCategoryId()).getName(),
                        income.getSource()
                ))
                .toList();
    }

    @PostMapping
    public IncomeResponse create(@Valid @RequestBody IncomeRequest request) {
        var income = incomeService.create(request);
        return new IncomeResponse(income.getId(), income.getDescription(), income.getAmount(), income.getDate(), income.getCategoryId(), categoryService.findById(income.getCategoryId()).getName(), income.getSource());
    }

    @PutMapping("/{id}")
    public IncomeResponse update(@PathVariable Long id, @Valid @RequestBody IncomeRequest request) {
        var income = incomeService.update(id, request);
        return new IncomeResponse(income.getId(), income.getDescription(), income.getAmount(), income.getDate(), income.getCategoryId(), categoryService.findById(income.getCategoryId()).getName(), income.getSource());
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        incomeService.delete(id);
    }
}
