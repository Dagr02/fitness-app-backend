package com.example.fitness_app_backend.dto.programs.update;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class UpdateProgramDayDTO {
    private int day;
    @NotEmpty(message = "Every day needs at least one exercise")
    private List<UpdateExerciseDTO> exercises;
}
