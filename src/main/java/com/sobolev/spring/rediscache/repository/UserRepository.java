package com.sobolev.spring.rediscache.repository;

import com.sobolev.spring.rediscache.entity.User;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface UserRepository extends CrudRepository<User, String> {
}
