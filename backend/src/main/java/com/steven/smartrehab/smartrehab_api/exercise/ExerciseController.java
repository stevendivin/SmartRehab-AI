package com.steven.smartrehab.smartrehab_api.exercise;

import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/exercises")
public class ExerciseController {

    private final ExerciseRepository exercises;

    public ExerciseController(ExerciseRepository exercises) {
        this.exercises = exercises;
    }

    @GetMapping
    public List<ExerciseResponse> list() {
        return exercises.findAll(Sort.by("id")).stream()
                .map(e -> new ExerciseResponse(e.getId(), e.getName()))
                .toList();
    }
}