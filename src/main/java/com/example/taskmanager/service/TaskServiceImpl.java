package com.example.taskmanager.service;

import com.example.taskmanager.dto.TaskRequest;
import com.example.taskmanager.dto.TaskResponse;
import com.example.taskmanager.entity.Task;
import com.example.taskmanager.entity.TaskStatus;
import com.example.taskmanager.exception.TaskNotFoundException;
import com.example.taskmanager.repository.TaskRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class TaskServiceImpl implements TaskService {

    private final TaskRepository taskRepository;

    @Override
    public TaskResponse createTask(TaskRequest taskRequest) {
        Task task = Task.builder()
                .title(normalizeTitle(taskRequest.getTitle()))
                .description(normalizeDescription(taskRequest.getDescription()))
                .status(taskRequest.getStatus())
                .build();

        Task savedTask = taskRepository.save(task);
        log.info("Created task with id={}", savedTask.getId());
        return mapToResponse(savedTask);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<TaskResponse> getTasks(String keyword, TaskStatus status, Pageable pageable) {
        String normalizedKeyword = normalizeKeyword(keyword);
        return taskRepository.search(normalizedKeyword, status, pageable)
                .map(this::mapToResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public TaskResponse getTaskById(Long id) {
        return mapToResponse(findTaskById(id));
    }

    @Override
    public TaskResponse updateTask(Long id, TaskRequest taskRequest) {
        Task task = findTaskById(id);
        task.setTitle(normalizeTitle(taskRequest.getTitle()));
        task.setDescription(normalizeDescription(taskRequest.getDescription()));
        task.setStatus(taskRequest.getStatus());

        Task updatedTask = taskRepository.save(task);
        log.info("Updated task with id={}", updatedTask.getId());
        return mapToResponse(updatedTask);
    }

    @Override
    public void deleteTask(Long id) {
        Task task = findTaskById(id);
        taskRepository.delete(task);
        log.info("Deleted task with id={}", id);
    }

    private Task findTaskById(Long id) {
        return taskRepository.findById(id)
                .orElseThrow(() -> new TaskNotFoundException("Task not found with id: " + id));
    }

    private TaskResponse mapToResponse(Task task) {
        return TaskResponse.builder()
                .id(task.getId())
                .title(task.getTitle())
                .description(task.getDescription())
                .status(task.getStatus())
                .createdDate(task.getCreatedDate())
                .build();
    }

    private String normalizeTitle(String title) {
        return title == null ? null : title.trim();
    }

    private String normalizeDescription(String description) {
        if (description == null) {
            return null;
        }
        String normalized = description.trim();
        return normalized.isEmpty() ? null : normalized;
    }

    private String normalizeKeyword(String keyword) {
        if (keyword == null) {
            return null;
        }
        String normalized = keyword.trim();
        return normalized.isEmpty() ? null : normalized;
    }
}
