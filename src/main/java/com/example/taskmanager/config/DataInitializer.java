package com.example.taskmanager.config;

import com.example.taskmanager.dto.TaskRequest;
import com.example.taskmanager.entity.TaskStatus;
import com.example.taskmanager.repository.TaskRepository;
import com.example.taskmanager.service.TaskService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
public class DataInitializer {

    private final TaskRepository taskRepository;
    private final TaskService taskService;

    @Bean
    public CommandLineRunner loadSampleData() {
        return args -> {
            if (taskRepository.count() > 0) {
                return;
            }

            taskService.createTask(TaskRequest.builder()
                    .title("Plan sprint backlog")
                    .description("Review open requests and finalize the next sprint scope.")
                    .status(TaskStatus.PENDING)
                    .build());

            taskService.createTask(TaskRequest.builder()
                    .title("Implement REST endpoints")
                    .description("Add CRUD APIs and verify request validation.")
                    .status(TaskStatus.IN_PROGRESS)
                    .build());

            taskService.createTask(TaskRequest.builder()
                    .title("Prepare Docker image")
                    .description("Create a production-friendly container image for deployment.")
                    .status(TaskStatus.DONE)
                    .build());

            taskService.createTask(TaskRequest.builder()
                    .title("Review UI copy")
                    .description("Make labels and messages clear for beginner-friendly usage.")
                    .status(TaskStatus.PENDING)
                    .build());

            taskService.createTask(TaskRequest.builder()
                    .title("Add unit tests")
                    .description("Cover the service layer for create, update, and delete flows.")
                    .status(TaskStatus.IN_PROGRESS)
                    .build());
        };
    }
}
