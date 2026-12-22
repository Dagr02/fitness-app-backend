package com.example.fitness_app_backend;

import com.example.fitness_app_backend.enums.UserRole;
import com.example.fitness_app_backend.model.*;
import com.example.fitness_app_backend.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class UserControllerTest extends IntegrationTest{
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

    @Test
    void shouldReturnNewestProgram() throws Exception{
        User owner = userRepo.save(new User("Test", "User", "owner@example.com", "irrelevant", UserRole.USER));

        Program oldProgram = new Program();
        oldProgram.setName("Old Program");
        oldProgram.setCreatedAt(LocalDateTime.now());
        oldProgram = programRepo.save(oldProgram);

        UserProgram upOld = new UserProgram();
        upOld.setProgram(oldProgram);
        upOld.setUser(owner);
        upOld = userProgramRepo.save(upOld);

        Program newProgram = new Program();
        newProgram.setName("New Program");
        newProgram.setCreatedAt(LocalDateTime.now());
        newProgram = programRepo.save(newProgram);

        UserProgram upNew = new UserProgram();
        upNew.setProgram(newProgram);
        upNew.setUser(owner);
        upNew = userProgramRepo.save(upNew);

        // Act
        mockMvc.perform(get("/users/program")
                        .with(user(owner)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.program.name").value("New Program"));
    }
}
