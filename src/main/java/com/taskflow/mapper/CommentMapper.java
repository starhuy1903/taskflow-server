package com.taskflow.mapper;

import com.taskflow.dto.response.CommentResponse;
import com.taskflow.entity.Comment;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring", uses = UserMapper.class)
public interface CommentMapper {
    CommentResponse toResponse(Comment comment);
}
