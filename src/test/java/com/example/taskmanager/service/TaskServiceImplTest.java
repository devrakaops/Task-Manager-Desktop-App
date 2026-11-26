package com.example.taskmanager.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.taskmanager.dto.TaskRequest;
import com.example.taskmanager.dto.TaskResponse;
import com.example.taskmanager.entity.Task;
import com.example.taskmanager.entity.TaskStatus;
import com.example.taskmanager.exception.TaskNotFoundException;
import com.example.taskmanager.repository.TaskRepository;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TaskServiceImplTest {

    @Mock
    private TaskRepository taskRepository;

    @InjectMocks
    private TaskServiceImpl taskService;

    @Test
    void createTaskShouldTrimTitleAndPersistTask() {
        TaskRequest request = TaskRequest.builder()
                .title("  Build API layer  ")
                .description("  Add endpoints for CRUD operations.  ")
                .status(TaskStatus.IN_PROGRESS)
                .build();

        when(taskRepository.save(any(Task.class))).thenAnswer(invocation -> {
            Task task = invocation.getArgument(0);
            task.setId(1L);
            task.setCreatedDate(LocalDateTime.of(2026, 4, 7, 12, 0));
            return task;
        });

        TaskResponse response = taskService.createTask(request);
        ArgumentCaptor<Task> taskCaptor = ArgumentCaptor.forClass(Task.class);
        verify(taskRepository).save(taskCaptor.capture());

        assertThat(taskCaptor.getValue().getTitle()).isEqualTo("Build API layer");
        assertThat(taskCaptor.getValue().getDescription()).isEqualTo("Add endpoints for CRUD operations.");
        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getStatus()).isEqualTo(TaskStatus.IN_PROGRESS);
    }

    @Test
    void updateTaskShouldThrowWhenTaskDoesNotExist() {
        when(taskRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.updateTask(99L, TaskRequest.builder()
                .title("Missing task")
                .description("This should fail")
                .status(TaskStatus.PENDING)
                .build()))
                .isInstanceOf(TaskNotFoundException.class)
                .hasMessage("Task not found with id: 99");
    }

    @Test
    void deleteTaskShouldRemoveExistingTask() {
        Task task = Task.builder()
                .id(5L)
                .title("Existing task")
                .description("Task to delete")
                .status(TaskStatus.DONE)
                .createdDate(LocalDateTime.now())
                .build();

        when(taskRepository.findById(5L)).thenReturn(Optional.of(task));

        taskService.deleteTask(5L);

        verify(taskRepository).delete(task);
    }
}
