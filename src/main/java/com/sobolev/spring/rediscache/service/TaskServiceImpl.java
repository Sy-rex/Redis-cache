package com.sobolev.spring.rediscache.service;

import com.sobolev.spring.rediscache.dto.CreateTaskRequest;
import com.sobolev.spring.rediscache.dto.TaskResponse;
import com.sobolev.spring.rediscache.dto.TaskStatsResponse;
import com.sobolev.spring.rediscache.dto.UpdateTaskRequest;
import com.sobolev.spring.rediscache.entity.Task;
import com.sobolev.spring.rediscache.entity.TaskStatus;
import com.sobolev.spring.rediscache.exception.TaskNotFoundException;
import com.sobolev.spring.rediscache.repository.TaskRepository;
import com.sobolev.spring.rediscache.util.TaskMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.context.annotation.Primary;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@Slf4j
@Primary
public class TaskServiceImpl implements TaskService {

    private final TaskRepository taskRepository;
    private final RedisTemplate<String,Object> redisTemplate;
    private final ValueOperations<String,Object> valueOperations;
    private final TaskMapper taskMapper;

    private static final String TASK_COUNT_KEY = "tasks:task_count";
    private static final String USER_TASKS_KEY_PREFIX = "user_tasks:";
    private static final String RECENT_TASKS_KEY = "tasks:recent";
    private static final String CACHE_STATS_KEY = "cache:stats";

    @Autowired
    public TaskServiceImpl(TaskRepository taskRepository,
                           RedisTemplate<String, Object> redisTemplate,
                           TaskMapper taskMapper) {
        this.taskRepository = taskRepository;
        this.redisTemplate = redisTemplate;
        this.valueOperations = redisTemplate.opsForValue();
        this.taskMapper = taskMapper;
    }

    @Override
    @Caching(
            put = @CachePut(value = "tasks", key = "#result.id"),
            evict = {
                    @CacheEvict(value = "user_tasks", allEntries = true),
                    @CacheEvict(value = "tasks_by_status", allEntries = true)
            }
    )
    public TaskResponse createTask(CreateTaskRequest request) {
        log.info("Creating new task: {}", request.getTitle());

        Task task = taskMapper.toEntity(request);
        task.setId(UUID.randomUUID().toString());
        task.setStatus(TaskStatus.PENDING);
        task.setCreatedAt(LocalDateTime.now());
        task.setUpdatedAt(LocalDateTime.now());

        Task savedTask = taskRepository.save(task);

        updateTaskCounters();
        trackRecentTask(savedTask.getId());

        log.debug("Task create successful: {}", savedTask.getId());
        return taskMapper.toResponse(savedTask);
    }

    @Override
    @Caching(put = @CachePut(value = "tasks", key = "#id"),
            evict = {
                @CacheEvict(value = "user_tasks", allEntries = true),
                    @CacheEvict(value = "tasks_by_status", allEntries = true)
            }
    )
    public TaskResponse updateTask(String id, UpdateTaskRequest request) {
        log.info("Updating task: {}", id);

        Task existingTask = taskRepository.findById(id)
                .orElseThrow(() -> new TaskNotFoundException("Task not found with id: " + id));

        Task updatedTask = taskMapper.updateEntityFromRequest(request, existingTask);
        updatedTask.setUpdatedAt(LocalDateTime.now());

        Task savedTask = taskRepository.save(updatedTask);

        log.debug("Task update successful: {}", id);
        return taskMapper.toResponse(savedTask);
    }

    @Override
    @Cacheable(value = "tasks", key = "#id")
    public TaskResponse getTaskById(String id) {
        log.info("Fetching task by id: {}", id);
        Task task = taskRepository.findById(id)
                .orElseThrow(() -> new TaskNotFoundException("Task not found with id: " + id));
        return taskMapper.toResponse(task);
    }

    @Override
    @Caching(evict = {
            @CacheEvict(value = "tasks", key = "#id"),
            @CacheEvict(value = "user_tasks", allEntries = true),
            @CacheEvict(value = "tasks_by_status", allEntries = true)
    })
    public void deleteTask(String id) {
        log.info("Deleting task: {}", id);

        if (!taskRepository.existsById(id)) {
            throw new TaskNotFoundException("Task not found with id: " + id);
        }

        taskRepository.deleteById(id);
        redisTemplate.opsForValue().decrement(TASK_COUNT_KEY);

        evictTaskStatusCache(id);
        redisTemplate.opsForSet().remove(RECENT_TASKS_KEY, id);

        log.debug("Task delete successfully: {}", id);
    }

    @Override
    public List<TaskResponse> getAllTasks() {
        log.info("Fetching all tasks");
        return taskMapper.toResponseList((List<Task>) taskRepository.findAll());
    }

    @Override
    @Cacheable(value = "user_tasks", key = "#userId")
    public List<TaskResponse> getTasksByUser(String userId) {
        log.info("Fetching tasks for user: {}", userId);
        return taskMapper.toResponseList(taskRepository.findByAssignedUser(userId));
    }

    @Override
    @Cacheable(value = "tasks_by_status", key = "#status.name()")
    public List<TaskResponse> getTasksByStatus(TaskStatus status) {
        log.info("Fetching tasks for status: {}", status);
        return taskMapper.toResponseList(taskRepository.findByStatus(status));
    }

    @Override
    public List<TaskResponse> getTasksByUserAndStatus(String userId, TaskStatus status) {
        log.info("Fetching tasks for user: {} with status: {}", userId, status);
        return taskMapper.toResponseList(taskRepository.
                findByStatusAndAssignedUser(status, userId));
    }

    @Override
    public TaskStatus getTaskStatus(String taskId) {
        String cacheKey = "task_status:" + taskId;

        TaskStatus status = (TaskStatus) redisTemplate.opsForValue().get(cacheKey);

        if (status == null) {
            Task task = taskRepository.findById(taskId)
                    .orElseThrow(() -> new TaskNotFoundException("Task not found with id: " + taskId));
            status = task.getStatus();

            valueOperations.set(cacheKey, status, Duration.ofMinutes(5));
            updateCacheStats("miss");
        }else {
            updateCacheStats("hit");
        }

        return status;
    }

    @Override
    public void evictTaskCache(String taskId) {
        redisTemplate.delete("tasks::" + taskId);
        evictTaskStatusCache(taskId);
    }

    @Override
    public void evictUserTaskCache(String userId) {
        redisTemplate.delete("user_tasks::" + userId);
    }

    @Override
    public TaskStatsResponse getTaskStatistics() {
        Long totalTasks = (Long) redisTemplate.opsForValue().get(TASK_COUNT_KEY);
        if (totalTasks == null) {
            totalTasks = taskRepository.count();
            valueOperations.set(TASK_COUNT_KEY, totalTasks);
        }

        Map<TaskStatus, Long> statusCounts = new HashMap<>();
        for (TaskStatus status : TaskStatus.values()){
            String cacheKey = "tasks:status_count:" + status.name();
            Long count = (Long) valueOperations.get(cacheKey);

            if (count == null) {
                count = taskRepository.findByStatus(status).stream().count();
                valueOperations.set(cacheKey, count, Duration.ofMinutes(5));
            }
            statusCounts.put(status, count);
        }

        Long activeUsers = (Long) redisTemplate.opsForSet().size("active_users");

        return new TaskStatsResponse(totalTasks, statusCounts, activeUsers);
    }

    @Override
    public Map<String, Object> getCacheStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalTasks", redisTemplate.opsForValue().get(TASK_COUNT_KEY));
        stats.put("recentTasks", redisTemplate.opsForSet().size(RECENT_TASKS_KEY));
        stats.put("cacheHits", valueOperations.get("cache_stats:hits"));
        stats.put("cacheMisses", valueOperations.get("cache_stats:misses"));
        return stats;
    }

    private void updateTaskCounters(){
        if (Boolean.FALSE.equals(redisTemplate.hasKey(TASK_COUNT_KEY))){
            long count = taskRepository.count();
            valueOperations.set(TASK_COUNT_KEY, count);
        }
        redisTemplate.opsForValue().increment(TASK_COUNT_KEY);
    }

    private void trackRecentTask(String taskId) {
        redisTemplate.opsForSet().add(RECENT_TASKS_KEY, taskId);

        if (redisTemplate.opsForSet().size(RECENT_TASKS_KEY) > 100) {
            redisTemplate.opsForSet().pop(RECENT_TASKS_KEY);
        }
    }

    private void evictTaskStatusCache(String taskId) {
        redisTemplate.delete("task_status:" + taskId);
    }

    private void updateCacheStats(String type) {
        String key = "cache_stats:" + type;
        redisTemplate.opsForValue().increment(key);
    }

}
