package com.financas.repository;

import com.financas.domain.Category;
import com.financas.domain.TransactionNature;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    List<Category> findByNature(TransactionNature nature);
}
