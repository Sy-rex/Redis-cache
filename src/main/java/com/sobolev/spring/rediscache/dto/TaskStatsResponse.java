package com.sobolev.spring.rediscache.dto;

import com.sobolev.spring.rediscache.entity.TaskStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TaskStatsResponse {
    private Long totalTasks;
    private Map<TaskStatus, Long> statusCounts;
    private Long activeUsers;
}
