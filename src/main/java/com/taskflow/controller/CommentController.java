package com.taskflow.controller;

import com.taskflow.dto.request.CreateCommentRequest;
import com.taskflow.dto.response.CommentResponse;
import com.taskflow.security.CurrentUserResolver;
import com.taskflow.service.CommentService;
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
@Tag(name = "Comments")
@SecurityRequirement(name = "bearerAuth")
public class CommentController {

    private final CommentService commentService;
    private final CurrentUserResolver currentUser;

    @GetMapping("/api/v1/tasks/{taskId}/comments")
    @Operation(summary = "List comments on a task")
    public List<CommentResponse> listComments(@PathVariable UUID taskId) {
        return commentService.listComments(taskId, currentUser.currentUserId());
    }

    @PostMapping("/api/v1/tasks/{taskId}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add a comment to a task")
    public CommentResponse addComment(@PathVariable UUID taskId,
                                      @Valid @RequestBody CreateCommentRequest request) {
        return commentService.addComment(taskId, request, currentUser.currentUserId());
    }

    @DeleteMapping("/api/v1/comments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete own comment")
    public void deleteComment(@PathVariable UUID id) {
        commentService.deleteComment(id, currentUser.currentUserId());
    }
}
