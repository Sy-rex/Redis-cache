package com.sobolev.spring.rediscache.service;

import com.sobolev.spring.rediscache.entity.User;
import com.sobolev.spring.rediscache.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import java.util.UUID;

@Service
public class UserService {

    private final UserRepository userRepository;

    @Autowired
    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }


    public User save(User user) {
        if (user.getId() == null || user.getId().isBlank()) {
            user.setId(UUID.randomUUID().toString());
        }
        return userRepository.save(user);
    }

    @Cacheable(key = "#id", value = "users")
    public User getById(String id) {
        return userRepository.findById(id).orElse(null);
    }
}
