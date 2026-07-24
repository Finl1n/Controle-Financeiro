package com.financas.controller;

import com.financas.dto.GoalRequest;
import com.financas.dto.GoalResponse;
import com.financas.service.GoalService;
import com.financas.service.ReportService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/goals")
public class GoalController {

    private final GoalService goalService;
    private final ReportService reportService;

    public GoalController(GoalService goalService, ReportService reportService) {
        this.goalService = goalService;
        this.reportService = reportService;
    }

    @GetMapping
    public List<GoalResponse> list() {
        return goalService.findAll().stream().map(reportService::toGoalResponse).toList();
    }

    @PostMapping
    public GoalResponse create(@Valid @RequestBody GoalRequest request) {
        var goal = goalService.create(request);
        return reportService.toGoalResponse(goal);
    }

    @PutMapping("/{id}")
    public GoalResponse update(@PathVariable Long id, @Valid @RequestBody GoalRequest request) {
        var goal = goalService.update(id, request);
        return reportService.toGoalResponse(goal);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        goalService.delete(id);
    }
}
