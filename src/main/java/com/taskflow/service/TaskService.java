package com.taskflow.service;

import com.taskflow.dto.request.CreateTaskRequest;
import com.taskflow.dto.request.UpdateTaskRequest;
import com.taskflow.dto.request.UpdateTaskStatusRequest;
import com.taskflow.dto.response.TaskResponse;
import com.taskflow.entity.*;
import com.taskflow.exception.ForbiddenException;
import com.taskflow.exception.ResourceNotFoundException;
import com.taskflow.mapper.TaskMapper;
import com.taskflow.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TaskService {

    private final TaskRepository taskRepository;
    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final UserRepository userRepository;
    private final TaskMapper taskMapper;
    private final SimpMessagingTemplate messagingTemplate;

    @Transactional(readOnly = true)
    public List<TaskResponse> listTasks(UUID projectId, UUID callerId, TaskStatus status, UUID assigneeId) {
        requireMembership(projectId, callerId);

        List<Task> tasks;
        if (status != null) {
            tasks = taskRepository.findAllByProjectIdAndStatus(projectId, status);
        } else if (assigneeId != null) {
            tasks = taskRepository.findAllByProjectIdAndAssigneeId(projectId, assigneeId);
        } else {
            tasks = taskRepository.findAllByProjectId(projectId);
        }

        return tasks.stream().map(taskMapper::toResponse).toList();
    }

    @Transactional
    public TaskResponse create(UUID projectId, CreateTaskRequest request, UUID callerId) {
        requireMembership(projectId, callerId);

        Project project = projectRepository.getReferenceById(projectId);
        User creator = userRepository.getReferenceById(callerId);

        User assignee = null;
        if (request.assigneeId() != null) {
            requireMembership(projectId, request.assigneeId());
            assignee = userRepository.getReferenceById(request.assigneeId());
        }

        Task task = Task.builder()
                .title(request.title())
                .description(request.description())
                .priority(request.priority() != null ? request.priority() : TaskPriority.MEDIUM)
                .dueDate(request.dueDate())
                .project(project)
                .assignee(assignee)
                .createdBy(creator)
                .build();

        return taskMapper.toResponse(taskRepository.save(task));
    }

    @Transactional(readOnly = true)
    public TaskResponse getById(UUID taskId, UUID callerId) {
        Task task = findTask(taskId);
        requireMembership(task.getProject().getId(), callerId);
        return taskMapper.toResponse(task);
    }

    @Transactional
    public TaskResponse update(UUID taskId, UpdateTaskRequest request, UUID callerId) {
        Task task = findTask(taskId);
        requireMembership(task.getProject().getId(), callerId);

        task.setTitle(request.title());
        task.setDescription(request.description());
        if (request.status() != null) task.setStatus(request.status());
        if (request.priority() != null) task.setPriority(request.priority());
        task.setDueDate(request.dueDate());

        if (request.assigneeId() != null) {
            requireMembership(task.getProject().getId(), request.assigneeId());
            task.setAssignee(userRepository.getReferenceById(request.assigneeId()));
        } else {
            task.setAssignee(null);
        }

        return taskMapper.toResponse(taskRepository.save(task));
    }

    @Transactional
    public TaskResponse updateStatus(UUID taskId, UpdateTaskStatusRequest request, UUID callerId) {
        Task task = findTask(taskId);
        requireMembership(task.getProject().getId(), callerId);
        task.setStatus(request.status());
        TaskResponse response = taskMapper.toResponse(taskRepository.save(task));

        messagingTemplate.convertAndSend("/topic/projects/" + task.getProject().getId() + "/tasks", response);
        return response;
    }

    @Transactional
    public void delete(UUID taskId, UUID callerId) {
        Task task = findTask(taskId);
        requireMembership(task.getProject().getId(), callerId);
        taskRepository.delete(task);
    }

    private Task findTask(UUID taskId) {
        return taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found"));
    }

    private void requireMembership(UUID projectId, UUID userId) {
        if (!projectMemberRepository.existsByProjectIdAndUserId(projectId, userId)) {
            throw new ForbiddenException("Access denied");
        }
    }
}
