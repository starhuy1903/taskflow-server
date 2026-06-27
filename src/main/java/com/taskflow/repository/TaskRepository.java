package com.taskflow.repository;

import com.taskflow.entity.Task;
import com.taskflow.entity.TaskStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface TaskRepository extends JpaRepository<Task, UUID> {

    @Query("SELECT t FROM Task t LEFT JOIN FETCH t.assignee WHERE t.project.id = :projectId")
    List<Task> findAllByProjectId(@Param("projectId") UUID projectId);

    @Query("SELECT t FROM Task t LEFT JOIN FETCH t.assignee WHERE t.project.id = :projectId AND t.status = :status")
    List<Task> findAllByProjectIdAndStatus(@Param("projectId") UUID projectId, @Param("status") TaskStatus status);

    @Query("SELECT t FROM Task t LEFT JOIN FETCH t.assignee WHERE t.project.id = :projectId AND t.assignee.id = :assigneeId")
    List<Task> findAllByProjectIdAndAssigneeId(@Param("projectId") UUID projectId, @Param("assigneeId") UUID assigneeId);
}
