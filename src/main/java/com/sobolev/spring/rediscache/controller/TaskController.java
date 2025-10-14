package com.sobolev.spring.rediscache.controller;

import com.sobolev.spring.rediscache.dto.CreateTaskRequest;
import com.sobolev.spring.rediscache.dto.TaskResponse;
import com.sobolev.spring.rediscache.dto.TaskStatsResponse;
import com.sobolev.spring.rediscache.dto.UpdateTaskRequest;
import com.sobolev.spring.rediscache.entity.TaskStatus;
import com.sobolev.spring.rediscache.service.TaskService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Objects;

@RestController
@RequestMapping("/api/tasks")
@Validated
public class TaskController {

    private final TaskService taskService;

    @Autowired
    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @PostMapping
    public ResponseEntity<TaskResponse> createTask(@Valid @RequestBody CreateTaskRequest request){
        TaskResponse taskResponse = taskService.createTask(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(taskResponse);
    }

    @GetMapping("/{id}")
    public ResponseEntity<TaskResponse> getTask(@PathVariable String id){
        TaskResponse taskResponse = taskService.getTaskById(id);
        return ResponseEntity.ok(taskResponse);
    }

    @PutMapping("/{id}")
    public ResponseEntity<TaskResponse> updateTask(@PathVariable String id,
                                                   @Valid @RequestBody UpdateTaskRequest request){
        TaskResponse taskResponse = taskService.updateTask(id, request);
        return ResponseEntity.ok(taskResponse);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTask(@PathVariable String id){
        taskService.deleteTask(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    public ResponseEntity<List<TaskResponse>> getAllTasks(){
        List<TaskResponse> taskResponses = taskService.getAllTasks();
        return ResponseEntity.ok(taskResponses);
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<TaskResponse>> getUserTasks(@PathVariable String userId){
        List<TaskResponse> responses = taskService.getTasksByUser(userId);
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/status/{status}")
    public ResponseEntity<List<TaskResponse>> getTasksByStatus(@PathVariable TaskStatus status){
        List<TaskResponse> responses = taskService.getTasksByStatus(status);
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/{id}/status")
    public ResponseEntity<TaskStatus> getTaskStatus(@PathVariable String id){
        TaskStatus status = taskService.getTaskStatus(id);
        return ResponseEntity.ok(status);
    }

    @GetMapping("/stats")
    public ResponseEntity<TaskStatsResponse> getStats(){
        TaskStatsResponse stats = taskService.getTaskStatistics();
        return ResponseEntity.ok(stats);
    }

    @GetMapping("/cache/stats")
    public ResponseEntity<Map<String, Object>> getCacheStats(){
        Map<String, Object> stats = taskService.getCacheStats();
        return ResponseEntity.ok(stats);
    }

    @DeleteMapping("/cache/{taskId}")
    public ResponseEntity<Void> evictTaskCache(@PathVariable String taskId){
        taskService.evictTaskCache(taskId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/user/{userId}/status/{status}")
    public ResponseEntity<List<TaskResponse>> getTasksByUserAndStatus(@PathVariable String userId,
                                                                      @PathVariable TaskStatus status){
        List<TaskResponse> responses = taskService.getTasksByUserAndStatus(userId, status);
        return ResponseEntity.ok(responses);
    }

    @DeleteMapping("/cache/user/{userId}")
    public ResponseEntity<Void> evictUserTaskCache(@PathVariable String userId){
        taskService.evictUserTaskCache(userId);
        return ResponseEntity.noContent().build();
    }
}
