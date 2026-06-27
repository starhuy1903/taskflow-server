package com.taskflow.controller;

import com.taskflow.dto.request.CreateTaskRequest;
import com.taskflow.dto.request.UpdateTaskRequest;
import com.taskflow.dto.request.UpdateTaskStatusRequest;
import com.taskflow.dto.response.TaskResponse;
import com.taskflow.entity.TaskStatus;
import com.taskflow.security.CurrentUserResolver;
import com.taskflow.service.TaskService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@Tag(name = "Tasks")
@SecurityRequirement(name = "bearerAuth")
public class TaskController {

    private final TaskService taskService;
    private final CurrentUserResolver currentUser;

    @GetMapping("/api/v1/projects/{projectId}/tasks")
    @Operation(summary = "List tasks in a project")
    public List<TaskResponse> listTasks(
            @PathVariable UUID projectId,
            @RequestParam(required = false) TaskStatus status,
            @RequestParam(required = false) UUID assigneeId) {
        return taskService.listTasks(projectId, currentUser.currentUserId(), status, assigneeId);
    }

    @PostMapping("/api/v1/projects/{projectId}/tasks")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a task in a project")
    public TaskResponse createTask(@PathVariable UUID projectId,
                                   @Valid @RequestBody CreateTaskRequest request) {
        return taskService.create(projectId, request, currentUser.currentUserId());
    }

    @GetMapping("/api/v1/tasks/{id}")
    @Operation(summary = "Get a single task with comments")
    public TaskResponse getTask(@PathVariable UUID id) {
        return taskService.getById(id, currentUser.currentUserId());
    }

    @PutMapping("/api/v1/tasks/{id}")
    @Operation(summary = "Update a task")
    public TaskResponse updateTask(@PathVariable UUID id,
                                   @Valid @RequestBody UpdateTaskRequest request) {
        return taskService.update(id, request, currentUser.currentUserId());
    }

    @PatchMapping("/api/v1/tasks/{id}/status")
    @Operation(summary = "Update task status (kanban drag)")
    public TaskResponse updateStatus(@PathVariable UUID id,
                                     @Valid @RequestBody UpdateTaskStatusRequest request) {
        return taskService.updateStatus(id, request, currentUser.currentUserId());
    }

    @DeleteMapping("/api/v1/tasks/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a task")
    public void deleteTask(@PathVariable UUID id) {
        taskService.delete(id, currentUser.currentUserId());
    }
}
