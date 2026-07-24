package com.financas.service;

import com.financas.domain.Goal;
import com.financas.dto.GoalRequest;
import com.financas.exception.ResourceNotFoundException;
import com.financas.repository.GoalRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class GoalService {

    private final GoalRepository goalRepository;

    public GoalService(GoalRepository goalRepository) {
        this.goalRepository = goalRepository;
    }

    public List<Goal> findAll() {
        return goalRepository.findAll();
    }

    public Goal findById(Long id) {
        return goalRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Meta não encontrada: " + id));
    }

    public Goal create(GoalRequest request) {
        return goalRepository.save(new Goal(request.name(), request.targetAmount(), request.currentAmount(), request.deadline(), request.status(), request.notes()));
    }

    public Goal update(Long id, GoalRequest request) {
        var goal = findById(id);
        goal.setName(request.name());
        goal.setTargetAmount(request.targetAmount());
        goal.setCurrentAmount(request.currentAmount());
        goal.setDeadline(request.deadline());
        goal.setStatus(request.status());
        goal.setNotes(request.notes());
        return goalRepository.save(goal);
    }

    public void delete(Long id) {
        if (!goalRepository.existsById(id)) {
            throw new ResourceNotFoundException("Meta não encontrada: " + id);
        }
        goalRepository.deleteById(id);
    }
}
