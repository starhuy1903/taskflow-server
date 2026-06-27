package com.taskflow.service;

import com.taskflow.dto.request.CreateProjectRequest;
import com.taskflow.dto.request.InviteMemberRequest;
import com.taskflow.dto.request.UpdateProjectRequest;
import com.taskflow.dto.response.PageResponse;
import com.taskflow.dto.response.ProjectResponse;
import com.taskflow.entity.Project;
import com.taskflow.entity.ProjectMember;
import com.taskflow.entity.ProjectRole;
import com.taskflow.entity.User;
import com.taskflow.exception.ConflictException;
import com.taskflow.exception.ForbiddenException;
import com.taskflow.exception.ResourceNotFoundException;
import com.taskflow.mapper.ProjectMapper;
import com.taskflow.repository.ProjectMemberRepository;
import com.taskflow.repository.ProjectRepository;
import com.taskflow.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final UserRepository userRepository;
    private final ProjectMapper projectMapper;

    @Transactional(readOnly = true)
    public PageResponse<ProjectResponse> listForUser(UUID userId, Pageable pageable) {
        Page<ProjectResponse> page = projectRepository
                .findAllByMemberUserId(userId, pageable)
                .map(projectMapper::toResponse);
        return PageResponse.from(page);
    }

    @Transactional
    public ProjectResponse create(CreateProjectRequest request, UUID ownerId) {
        User owner = userRepository.findById(ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Project project = Project.builder()
                .name(request.name())
                .description(request.description())
                .owner(owner)
                .build();
        projectRepository.save(project);

        ProjectMember membership = ProjectMember.builder()
                .project(project)
                .user(owner)
                .role(ProjectRole.OWNER)
                .build();
        projectMemberRepository.save(membership);

        return projectMapper.toResponse(project);
    }

    @Transactional(readOnly = true)
    public ProjectResponse getById(UUID projectId, UUID userId) {
        Project project = findProjectAndCheckMembership(projectId, userId);
        return projectMapper.toResponse(project);
    }

    @Transactional
    public ProjectResponse update(UUID projectId, UpdateProjectRequest request, UUID userId) {
        Project project = findProjectAndCheckOwner(projectId, userId);
        project.setName(request.name());
        project.setDescription(request.description());
        return projectMapper.toResponse(projectRepository.save(project));
    }

    @Transactional
    public void delete(UUID projectId, UUID userId) {
        findProjectAndCheckOwner(projectId, userId);
        projectRepository.deleteById(projectId);
    }

    @Transactional
    public void inviteMember(UUID projectId, InviteMemberRequest request, UUID callerId) {
        findProjectAndCheckOwner(projectId, callerId);

        User invitee = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + request.email()));

        if (projectMemberRepository.existsByProjectIdAndUserId(projectId, invitee.getId())) {
            throw new ConflictException("User is already a member");
        }

        Project project = projectRepository.getReferenceById(projectId);
        ProjectMember member = ProjectMember.builder()
                .project(project)
                .user(invitee)
                .role(ProjectRole.MEMBER)
                .build();
        projectMemberRepository.save(member);
    }

    @Transactional
    public void removeMember(UUID projectId, UUID targetUserId, UUID callerId) {
        findProjectAndCheckOwner(projectId, callerId);

        ProjectMember member = projectMemberRepository.findByProjectIdAndUserId(projectId, targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Member not found"));

        if (member.getRole() == ProjectRole.OWNER) {
            throw new ForbiddenException("Cannot remove the project owner");
        }

        projectMemberRepository.delete(member);
    }

    private Project findProjectAndCheckMembership(UUID projectId, UUID userId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found"));
        if (!projectMemberRepository.existsByProjectIdAndUserId(projectId, userId)) {
            throw new ForbiddenException("Access denied");
        }
        return project;
    }

    private Project findProjectAndCheckOwner(UUID projectId, UUID userId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found"));
        if (!projectMemberRepository.existsByProjectIdAndUserIdAndRole(projectId, userId, ProjectRole.OWNER)) {
            throw new ForbiddenException("Only project owner can perform this action");
        }
        return project;
    }
}
