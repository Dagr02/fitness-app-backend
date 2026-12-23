package com.example.fitness_app_backend.dto.programs.create;


import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class CreateProgramDayDTO {
    private int day;
    @NotEmpty(message = "Every day needs at least one exercise")
    private List<CreateExerciseDTO> exercises;

}
