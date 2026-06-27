package com.taskflow.dto.response;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ProjectResponse(
        UUID id,
        String name,
        String description,
        UserResponse owner,
        List<ProjectMemberResponse> members,
        Instant createdAt
) {}
