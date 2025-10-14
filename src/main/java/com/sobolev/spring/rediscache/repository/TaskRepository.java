package com.sobolev.spring.rediscache.repository;

import com.sobolev.spring.rediscache.entity.Task;
import com.sobolev.spring.rediscache.entity.TaskStatus;
import org.springframework.data.repository.CrudRepository;

import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TaskRepository extends CrudRepository<Task, String> {
    List<Task> findByStatus(TaskStatus status);
    List<Task> findByAssignedUser(String user);
    List<Task> findByStatusAndAssignedUser(TaskStatus status, String user);
}
