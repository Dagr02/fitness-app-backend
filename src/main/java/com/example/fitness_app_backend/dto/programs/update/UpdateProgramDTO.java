package com.example.fitness_app_backend.dto.programs.update;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class UpdateProgramDTO {
    private Long programId; // required to identify program
    private String name;
    private String description;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    @NotNull(message = "Workouts are required")
    private List<@Valid @NotNull(message = "Every day needs at least one exercise") UpdateProgramDayDTO> workouts;
}
