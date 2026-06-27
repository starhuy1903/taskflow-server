package com.taskflow.dto.request;

import com.taskflow.entity.TaskPriority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.UUID;

public record CreateTaskRequest(
        @NotBlank @Size(max = 255) String title,
        String description,
        TaskPriority priority,
        LocalDate dueDate,
        UUID assigneeId
) {}
