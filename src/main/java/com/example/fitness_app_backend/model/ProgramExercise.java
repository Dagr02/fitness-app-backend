package com.example.fitness_app_backend.model;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.ColumnDefault;

import java.util.List;

@Entity
@Data
@Table(name = "program_exercise")
public class ProgramExercise {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "program_id")
    private Program program;

    @ManyToOne
    @JoinColumn(name = "exercise_id")
    private Exercise exercise;

    private int sets;
    private int reps;
    private Double weight;
    private int orderIndex;
    private int dayNumber;

    @ColumnDefault("false")
    @Column(nullable = false)
    private boolean archived;

    @OneToMany(mappedBy = "programExercise")
    private List<UserExerciseLog> userProgramExercises;
}
