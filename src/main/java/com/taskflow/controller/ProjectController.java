package com.taskflow.controller;

import com.taskflow.dto.request.CreateProjectRequest;
import com.taskflow.dto.request.InviteMemberRequest;
import com.taskflow.dto.request.UpdateProjectRequest;
import com.taskflow.dto.response.PageResponse;
import com.taskflow.dto.response.ProjectResponse;
import com.taskflow.security.CurrentUserResolver;
import com.taskflow.service.ProjectService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/projects")
@RequiredArgsConstructor
@Tag(name = "Projects")
@SecurityRequirement(name = "bearerAuth")
public class ProjectController {

    private final ProjectService projectService;
    private final CurrentUserResolver currentUser;

    @GetMapping
    @Operation(summary = "List projects for current user")
    public PageResponse<ProjectResponse> listProjects(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt,desc") String sort
    ) {
        String[] sortParts = sort.split(",");
        Sort.Direction direction = sortParts.length > 1 && sortParts[1].equalsIgnoreCase("asc") ? Sort.Direction.ASC : Sort.Direction.DESC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortParts[0]));
        return projectService.listForUser(currentUser.currentUserId(), pageable);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a new project")
    public ProjectResponse createProject(@Valid @RequestBody CreateProjectRequest request) {
        return projectService.create(request, currentUser.currentUserId());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get project details")
    public ProjectResponse getProject(@PathVariable UUID id) {
        return projectService.getById(id, currentUser.currentUserId());
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update project (owner only)")
    public ProjectResponse updateProject(@PathVariable UUID id,
                                         @Valid @RequestBody UpdateProjectRequest request) {
        return projectService.update(id, request, currentUser.currentUserId());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete project (owner only)")
    public void deleteProject(@PathVariable UUID id) {
        projectService.delete(id, currentUser.currentUserId());
    }

    @PostMapping("/{id}/members")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Invite a member by email (owner only)")
    public void inviteMember(@PathVariable UUID id,
                             @Valid @RequestBody InviteMemberRequest request) {
        projectService.inviteMember(id, request, currentUser.currentUserId());
    }

    @DeleteMapping("/{id}/members/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Remove a member (owner only)")
    public void removeMember(@PathVariable UUID id, @PathVariable UUID userId) {
        projectService.removeMember(id, userId, currentUser.currentUserId());
    }
}
