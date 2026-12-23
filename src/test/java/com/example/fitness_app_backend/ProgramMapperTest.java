package com.example.fitness_app_backend;

import com.example.fitness_app_backend.dto.programs.UserProgramDTO;
import com.example.fitness_app_backend.mapper.ProgramMapper;
import com.example.fitness_app_backend.model.Exercise;
import com.example.fitness_app_backend.model.Program;
import com.example.fitness_app_backend.model.ProgramExercise;
import com.example.fitness_app_backend.model.UserExerciseLog;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;

class ProgramMapperTest {

    ProgramMapper mapper = new ProgramMapper();

    ProgramExercise day1 = exerciseOnDay(1);
    ProgramExercise day2 = exerciseOnDay(2);
    ProgramExercise day3 = exerciseOnDay(3);

    @Test
    void secondWeekContinuesFromTheLatestWorkout() {
        // Days 1, 2 and 3 done in week one, then day 1 again in week two
        List<UserExerciseLog> logs = List.of(
                logOn(day1, "2026-01-05"),
                logOn(day2, "2026-01-06"),
                logOn(day3, "2026-01-07"),
                logOn(day1, "2026-01-12"));

        UserProgramDTO result = mapper.toUserProgramDTO(new Program(), List.of(day1, day2, day3), logs);

        // TODO: which day should come next? Check result.getCurrentDay()
        assertThat(result.getCurrentDay()).isEqualTo(2);
    }

    private ProgramExercise exerciseOnDay(int day) {
        ProgramExercise row = new ProgramExercise();
        row.setId((long) day);
        row.setExercise(new Exercise());
        row.setDayNumber(day);
        return row;
    }

    private UserExerciseLog logOn(ProgramExercise row, String date) {
        UserExerciseLog log = new UserExerciseLog();
        log.setProgramExercise(row);
        log.setSetNumber(1);
        log.setWorkoutDate(LocalDate.parse(date).atStartOfDay());
        return log;
    }
}
