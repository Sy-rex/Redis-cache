package com.sobolev.spring.rediscache.util;

import com.sobolev.spring.rediscache.dto.CreateTaskRequest;
import com.sobolev.spring.rediscache.dto.TaskResponse;
import com.sobolev.spring.rediscache.dto.UpdateTaskRequest;
import com.sobolev.spring.rediscache.entity.Task;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

@Component
public class TaskMapper {

    public Task toEntity(CreateTaskRequest request) {
        if (request == null) return null;

        Task task = new Task();
        task.setTitle(request.getTitle());
        task.setDescription(request.getDescription());
        task.setAssignedUser(request.getAssignedUser());
        return task;
    }

    public TaskResponse toResponse(Task task) {
        if (task == null) return null;

        return new TaskResponse(
                task.getId(),
                task.getTitle(),
                task.getDescription(),
                task.getStatus(),
                task.getCreatedAt(),
                task.getUpdatedAt(),
                task.getAssignedUser()
        );
    }

    public Task updateEntityFromRequest(UpdateTaskRequest request, Task existingTask) {
        if (request == null || existingTask == null) return existingTask;

        if (request.getTitle() != null){
            existingTask.setTitle(request.getTitle());
        }
        if (request.getDescription() != null){
            existingTask.setDescription(request.getDescription());
        }
        if (request.getAssignedUser() != null){
            existingTask.setAssignedUser(request.getAssignedUser());
        }
        if (request.getStatus() != null){
            existingTask.setStatus(request.getStatus());
        }

        return existingTask;
    }

    public List<TaskResponse> toResponseList(List<Task> tasks) {
        return tasks.stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }
}
