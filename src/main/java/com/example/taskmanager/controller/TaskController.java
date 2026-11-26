package com.example.taskmanager.controller;

import com.example.taskmanager.dto.TaskRequest;
import com.example.taskmanager.dto.TaskResponse;
import com.example.taskmanager.entity.TaskStatus;
import com.example.taskmanager.service.TaskService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/tasks")
@RequiredArgsConstructor
public class TaskController {

    private final TaskService taskService;

    @GetMapping
    public String listTasks(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) TaskStatus status,
            Model model) {

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdDate"));
        Page<TaskResponse> taskPage = taskService.getTasks(keyword, status, pageable);

        model.addAttribute("taskPage", taskPage);
        model.addAttribute("tasks", taskPage.getContent());
        model.addAttribute("taskStatuses", TaskStatus.values());
        model.addAttribute("selectedStatus", status);
        model.addAttribute("keyword", keyword == null ? "" : keyword);
        model.addAttribute("size", size);
        return "tasks";
    }

    @GetMapping("/new")
    public String showCreateForm(Model model) {
        model.addAttribute("taskRequest", TaskRequest.builder().status(TaskStatus.PENDING).build());
        model.addAttribute("taskStatuses", TaskStatus.values());
        model.addAttribute("formTitle", "Create Task");
        model.addAttribute("submitLabel", "Create Task");
        return "task-form";
    }

    @PostMapping
    public String createTask(
            @Valid @ModelAttribute("taskRequest") TaskRequest taskRequest,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            populateFormModel(model, "Create Task", "Create Task");
            return "task-form";
        }

        taskService.createTask(taskRequest);
        redirectAttributes.addFlashAttribute("successMessage", "Task created successfully.");
        return "redirect:/tasks";
    }

    @GetMapping("/{id}/edit")
    public String showEditForm(@PathVariable Long id, Model model) {
        TaskResponse task = taskService.getTaskById(id);
        model.addAttribute("taskRequest", TaskRequest.builder()
                .title(task.getTitle())
                .description(task.getDescription())
                .status(task.getStatus())
                .build());
        model.addAttribute("taskId", id);
        populateFormModel(model, "Edit Task", "Update Task");
        return "task-form";
    }

    @PostMapping("/{id}/edit")
    public String updateTask(
            @PathVariable Long id,
            @Valid @ModelAttribute("taskRequest") TaskRequest taskRequest,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            model.addAttribute("taskId", id);
            populateFormModel(model, "Edit Task", "Update Task");
            return "task-form";
        }

        taskService.updateTask(id, taskRequest);
        redirectAttributes.addFlashAttribute("successMessage", "Task updated successfully.");
        return "redirect:/tasks";
    }

    @PostMapping("/{id}/delete")
    public String deleteTask(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        taskService.deleteTask(id);
        redirectAttributes.addFlashAttribute("successMessage", "Task deleted successfully.");
        return "redirect:/tasks";
    }

    private void populateFormModel(Model model, String formTitle, String submitLabel) {
        model.addAttribute("taskStatuses", TaskStatus.values());
        model.addAttribute("formTitle", formTitle);
        model.addAttribute("submitLabel", submitLabel);
    }
}
