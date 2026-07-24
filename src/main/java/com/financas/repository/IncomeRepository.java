package com.financas.repository;

import com.financas.domain.Income;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface IncomeRepository extends JpaRepository<Income, Long> {
    List<Income> findByDateBetweenOrderByDateDescIdDesc(LocalDate start, LocalDate end);
    List<Income> findTop5ByOrderByDateDescIdDesc();
}
