package com.sobolev.spring.rediscache.service;

import com.sobolev.spring.rediscache.dto.CreateTaskRequest;
import com.sobolev.spring.rediscache.dto.TaskResponse;
import com.sobolev.spring.rediscache.dto.TaskStatsResponse;
import com.sobolev.spring.rediscache.dto.UpdateTaskRequest;
import com.sobolev.spring.rediscache.entity.TaskStatus;

import java.util.List;
import java.util.Map;

public interface TaskService {
    TaskResponse createTask(CreateTaskRequest request);
    TaskResponse updateTask(String id, UpdateTaskRequest request);
    TaskResponse getTaskById(String id);
    void deleteTask(String id);

    List<TaskResponse> getAllTasks();
    List<TaskResponse> getTasksByUser(String userId);
    List<TaskResponse> getTasksByStatus(TaskStatus status);
    List<TaskResponse> getTasksByUserAndStatus(String userId, TaskStatus status);

    TaskStatus getTaskStatus(String taskId);
    void evictTaskCache(String taskId);
    void evictUserTaskCache(String userId);

    TaskStatsResponse getTaskStatistics();
    Map<String, Object> getCacheStats();
}
