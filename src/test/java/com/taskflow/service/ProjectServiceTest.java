package com.taskflow.service;

import com.taskflow.dto.request.CreateProjectRequest;
import com.taskflow.dto.response.ProjectResponse;
import com.taskflow.entity.Project;
import com.taskflow.entity.ProjectMember;
import com.taskflow.entity.ProjectRole;
import com.taskflow.entity.User;
import com.taskflow.exception.ForbiddenException;
import com.taskflow.mapper.ProjectMapper;
import com.taskflow.repository.ProjectMemberRepository;
import com.taskflow.repository.ProjectRepository;
import com.taskflow.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProjectServiceTest {

    @Mock ProjectRepository projectRepository;
    @Mock ProjectMemberRepository projectMemberRepository;
    @Mock UserRepository userRepository;
    @Mock ProjectMapper projectMapper;

    @InjectMocks ProjectService projectService;

    private UUID ownerId;
    private User owner;
    private Project project;

    @BeforeEach
    void setUp() {
        ownerId = UUID.randomUUID();
        owner = User.builder().id(ownerId).email("owner@example.com").fullName("Owner").build();
        project = Project.builder().id(UUID.randomUUID()).name("Test Project").owner(owner).build();
    }

    @Test
    void create_saves_project_and_owner_membership() {
        when(userRepository.findById(ownerId)).thenReturn(Optional.of(owner));
        when(projectRepository.save(any())).thenReturn(project);
        when(projectMapper.toResponse(any())).thenReturn(
                new ProjectResponse(project.getId(), "Test Project", null, null, null, null));

        ProjectResponse response = projectService.create(
                new CreateProjectRequest("Test Project", null), ownerId);

        assertThat(response.name()).isEqualTo("Test Project");
        verify(projectMemberRepository).save(argThat(m -> m.getRole() == ProjectRole.OWNER));
    }

    @Test
    void delete_throws_forbidden_when_not_owner() {
        UUID nonOwnerId = UUID.randomUUID();
        when(projectRepository.findById(project.getId())).thenReturn(Optional.of(project));
        when(projectMemberRepository.existsByProjectIdAndUserIdAndRole(
                project.getId(), nonOwnerId, ProjectRole.OWNER)).thenReturn(false);

        assertThatThrownBy(() -> projectService.delete(project.getId(), nonOwnerId))
                .isInstanceOf(ForbiddenException.class);

        verify(projectRepository, never()).deleteById(any());
    }
}
