package com.financas.repository;

import com.financas.domain.Expense;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {
    List<Expense> findByDateBetweenOrderByDateDescIdDesc(LocalDate start, LocalDate end);
    List<Expense> findTop5ByOrderByDateDescIdDesc();
}
