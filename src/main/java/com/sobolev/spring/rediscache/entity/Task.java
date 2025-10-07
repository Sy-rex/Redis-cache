package com.sobolev.spring.rediscache.controller;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.redis.core.RedisHash;

@Data
@RedisHash("Task")
public class Task {
    @Id
    private String id;
    private String title;
    private String description;
    
}
