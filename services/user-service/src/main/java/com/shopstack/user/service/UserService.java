package com.shopstack.user.service;

import com.shopstack.common.error.DuplicateResourceException;
import com.shopstack.common.error.ResourceNotFoundException;
import com.shopstack.user.api.CreateUserRequest;
import com.shopstack.user.api.UpdateUserRequest;
import com.shopstack.user.api.UserResponse;
import com.shopstack.user.domain.User;
import com.shopstack.user.repo.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;

/**
 * Cache-aside on user reads: check Redis, fall through to PostgreSQL on a miss,
 * populate with a TTL. Updates write to PostgreSQL and EVICT the cache key, so the
 * next read repopulates from the source of truth (no stale reads, no write-through
 * complexity). X-Cache on the response makes hits and misses visible.
 */
@Service
public class UserService {

    private static final Logger log = LoggerFactory.getLogger(UserService.class);
    private static final Duration TTL = Duration.ofMinutes(5);
    private static final String KEY_PREFIX = "users::";

    private final UserRepository users;
    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;

    public record CachedUser(UserResponse user, boolean cacheHit) {
    }

    public UserService(UserRepository users, StringRedisTemplate redis, ObjectMapper objectMapper) {
        this.users = users;
        this.redis = redis;
        this.objectMapper = objectMapper;
    }

    public UserResponse create(CreateUserRequest request) {
        if (users.existsByEmail(request.email())) {
            throw new DuplicateResourceException("a user with email " + request.email() + " already exists");
        }
        try {
            return UserResponse.from(users.save(new User(request.name(), request.email())));
        } catch (DataIntegrityViolationException e) {
            throw new DuplicateResourceException("a user with email " + request.email() + " already exists");
        }
    }

    public CachedUser get(long id) {
        String key = KEY_PREFIX + id;
        String cached = redis.opsForValue().get(key);
        if (cached != null) {
            log.info("cache HIT {}", key);
            return new CachedUser(objectMapper.readValue(cached, UserResponse.class), true);
        }
        log.info("cache MISS {}, loading from postgres", key);
        User user = users.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("user " + id + " not found"));
        UserResponse response = UserResponse.from(user);
        redis.opsForValue().set(key, objectMapper.writeValueAsString(response), TTL);
        return new CachedUser(response, false);
    }

    public UserResponse update(long id, UpdateUserRequest request) {
        User user = users.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("user " + id + " not found"));
        user.setName(request.name());
        if (request.email() != null && !request.email().equals(user.getEmail())) {
            if (users.existsByEmail(request.email())) {
                throw new DuplicateResourceException("a user with email " + request.email() + " already exists");
            }
            user.setEmail(request.email());
        }
        User saved = users.save(user);
        // Invalidation: delete, do not update. The next read repopulates from the DB.
        redis.delete(KEY_PREFIX + id);
        log.info("cache EVICT users::{}", id);
        return UserResponse.from(saved);
    }
}
