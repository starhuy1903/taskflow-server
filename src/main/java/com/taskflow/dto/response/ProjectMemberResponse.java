package com.taskflow.dto.response;

import com.taskflow.entity.ProjectRole;

import java.time.Instant;
import java.util.UUID;

public record ProjectMemberResponse(
        UUID userId,
        String email,
        String fullName,
        ProjectRole role,
        Instant joinedAt
) {}
