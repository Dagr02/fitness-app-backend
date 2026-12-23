package com.example.fitness_app_backend;

import com.example.fitness_app_backend.enums.UserRole;
import com.example.fitness_app_backend.model.*;
import com.example.fitness_app_backend.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;
import static org.assertj.core.api.Assertions.assertThat;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;

class ProgramUpdateTest extends IntegrationTest {

    @Autowired
    MockMvc mockMvc;
    @Autowired
    UserRepo userRepo;
    @Autowired
    ExerciseRepo exerciseRepo;
    @Autowired
    ProgramRepo programRepo;
    @Autowired
    ProgramExerciseRepo programExerciseRepo;
    @Autowired
    UserProgramRepo userProgramRepo;
    @Autowired UserExerciseLogRepo logRepo;

    User owner;
    Exercise squat;
    Program program;
    ProgramExercise planned;

    @BeforeEach
    void setup(){
        owner = userRepo.save(new User("Test", "User", "owner@example.com", "irrelevant", UserRole.USER));
        squat = new Exercise();
        squat.setName("Squat");
        squat = exerciseRepo.save(squat);

        program = new Program();
        program.setName("Program A");
        program.setCreatedAt(LocalDateTime.now());
        program = programRepo.save(program);

        planned = new ProgramExercise();
        planned.setProgram(program);
        planned.setExercise(squat);
        planned.setSets(3);
        planned.setReps(5);
        planned.setDayNumber(1);
        planned = programExerciseRepo.save(planned);

        UserProgram up = new UserProgram();
        up.setProgram(program);
        up.setUser(owner);
        up = userProgramRepo.save(up);

        UserExerciseLog uel = new UserExerciseLog();
        uel.setUser(owner);
        uel.setProgramExercise(planned);
        uel.setCompletedReps(5);
        uel.setSetNumber(1);
        uel.setWeightUsed(100.00d);
        uel = logRepo.save(uel);
    }

    @Test
    void editingAProgramKeepsItsLoggedWorkouts() throws Exception {
        String body = """
                {
                  "programId": %d,
                  "name": "New name",
                  "workouts": [
                    { "day": 1, "exercises": [
                      { "programExerciseId": %d, "exerciseId": %d, "sets": 4, "reps": 8 }
                    ]}
                  ]
                }
                """.formatted(program.getId(), planned.getId(), squat.getId());

        // Act
        mockMvc.perform(put("/api/programs/custom/update")
                        .with(user(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk());


        Program updated = programRepo.findById(program.getId()).orElseThrow();
        assertThat(updated.getName()).isEqualTo("New name");

        List<UserExerciseLog> logs = logRepo.findByUserIdAndProgramId(owner.getId(), program.getId());
        assertThat(logs).hasSize(1);
    }

    @Test
    void removingAnExerciseKeepsItsLoggedWorkouts() throws Exception {
        String body = """
            {
              "programId": %d,
              "name": "Program A",
              "workouts": []
            }
            """.formatted(program.getId());

        mockMvc.perform(put("/api/programs/custom/update")
                        .with(user(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.days").isEmpty());

        List<UserExerciseLog> logs = logRepo.findByUserIdAndProgramId(owner.getId(), program.getId());
        assertThat(logs).hasSize(1);
    }

    @Test
    void deletingAProgramKeepsItsLoggedWorkouts() throws Exception {
        mockMvc.perform(delete("/api/programs/{id}", program.getId())
                        .with(user(owner)))
                .andExpect(status().isNoContent());

        assertThat(userProgramRepo.findByUserIdAndProgramId(owner.getId(),program.getId())).isEmpty();
        List<UserExerciseLog> logs = logRepo.findByUserIdAndProgramId(owner.getId(), program.getId());
        assertThat(logs).hasSize(1);
    }

    @Test
    void aUserCannotEditSomeoneElsesProgram() throws Exception{
        User stranger = userRepo.save(new User("Stranger", "User", "stranger@example.com", "irrelevant", UserRole.USER));
        String body = """
                {
                  "programId": %d,
                  "name": "Hacked",
                   "workouts": []
                }
                """.formatted(program.getId());

        mockMvc.perform(put("/api/programs/custom/update")
                        .with(user(stranger))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());

        Program unchanged = programRepo.findById(program.getId()).orElseThrow();
        assertThat(unchanged.getName()).isEqualTo("Program A");
    }

    @Test
    void aBadRequestThrowsProperError() throws Exception{
        String body = """
                {
                  "programId": %d,
                  "name": "Hacked",
                  "sggm",,,
                }
                """.formatted(program.getId());

        mockMvc.perform(put("/api/programs/custom/update")
                        .with(user(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        body = """
                {
                  "programId": %d,
                  "name": "Hacked",
                }
                """.formatted(program.getId());

        mockMvc.perform(put("/api/programs/custom/update")
                        .with(user(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void aUserCannotLogAWorkoutOnSomeoneElsesProgram() throws Exception {
        User stranger = userRepo.save(new User("Stranger", "User", "stranger@example.com", "irrelevant", UserRole.USER));

        String body = """
            [
              {
                "programExerciseId": %d,
                "setNumber": 1,
                "completedReps": 5,
                "weightUsed": 100.0,
                "workoutDate": "2026-01-05T09:00:00"
              }
            ]
            """.formatted(planned.getId());

        mockMvc.perform(post("/users/log-workout")
                        .with(user(stranger))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());

        List<UserExerciseLog> logs = logRepo.findByUserIdAndProgramId(stranger.getId(), program.getId());
        assertThat(logs).isEmpty();
    }

    @Test
    void creatingAProgramSavesItForTheUser() throws Exception {
        User newUser = userRepo.save(new User("New", "User", "new@example.com", "irrelevant", UserRole.USER));

        String body = """
            {
              "name": "My plan",
              "workouts": [
                { "day": 1, "exercises": [
                  { "exerciseId": %d, "sets": 3, "reps": 5, "weight": 62.5 }
                ]}
              ]
            }
            """.formatted(squat.getId());

        mockMvc.perform(post("/api/programs/custom")
                        .with(user(newUser))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.program.name").value("My plan"))
                .andExpect(jsonPath("$.days[0].exercises[0].exerciseName").value("Squat"))
                .andExpect(jsonPath("$.days[0].exercises[0].weight").value(62.5));

        assertThat(userProgramRepo.findFirstByUserIdOrderByIdDesc(newUser.getId())).isPresent();
    }

    @Test
    void creatingAProgramWithAnUnknownExerciseSavesNothing() throws Exception {
        long programsBefore = programRepo.count();

        String body = """
            {
              "name": "Broken plan",
              "workouts": [
                { "day": 1, "exercises": [
                  { "exerciseId": 999999, "sets": 3, "reps": 5 }
                ]}
              ]
            }
            """;

        mockMvc.perform(post("/api/programs/custom")
                        .with(user(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isNotFound());

        assertThat(programRepo.count()).isEqualTo(programsBefore);
    }

    @Test
    void aUserCanLogTheirOwnWorkout() throws Exception {
        String body = """
            [
              {
                "programExerciseId": %d,
                "setNumber": 2,
                "completedReps": 8,
                "weightUsed": 60.0,
                "workoutDate": "2026-01-05T09:00:00"
              }
            ]
            """.formatted(planned.getId());

        mockMvc.perform(post("/users/log-workout")
                        .with(user(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk());

        List<UserExerciseLog> logs = logRepo.findByUserIdAndProgramId(owner.getId(), program.getId());
        assertThat(logs).hasSize(2);
    }

    @Test
    void creatingAProgramWithAMissingDayIsABadRequest() throws Exception {
        String body = """
        {
          "name": "Missing day",
          "workouts": [
            null,
            { "day": 2, "exercises": [
              { "exerciseId": %d, "sets": 3, "reps": 5 }
            ]}
          ]
        }
        """.formatted(squat.getId());

        mockMvc.perform(post("/api/programs/custom")
                        .with(user(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Every day needs at least one exercise"));
    }

}

