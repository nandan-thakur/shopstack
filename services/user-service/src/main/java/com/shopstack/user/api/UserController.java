package com.shopstack.user.api;

import com.shopstack.common.error.DuplicateResourceException;
import com.shopstack.common.error.ResourceNotFoundException;
import com.shopstack.common.web.PageResponse;
import com.shopstack.user.domain.User;
import com.shopstack.user.repo.UserRepository;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/users")
public class UserController {

    private final UserRepository users;

    public UserController(UserRepository users) {
        this.users = users;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse create(@Valid @RequestBody CreateUserRequest request) {
        if (users.existsByEmail(request.email())) {
            throw new DuplicateResourceException("a user with email " + request.email() + " already exists");
        }
        try {
            return UserResponse.from(users.save(new User(request.name(), request.email())));
        } catch (DataIntegrityViolationException e) {
            // Unique constraint raced with a concurrent insert.
            throw new DuplicateResourceException("a user with email " + request.email() + " already exists");
        }
    }

    @GetMapping("/{id}")
    public UserResponse get(@PathVariable long id) {
        return users.findById(id)
                .map(UserResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("user " + id + " not found"));
    }

    @GetMapping
    public PageResponse<UserResponse> list(@RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "20") int size) {
        size = Math.clamp(size, 1, 100);
        return PageResponse.from(
                users.findAll(PageRequest.of(Math.max(page, 0), size, Sort.by("id"))),
                UserResponse::from);
    }
}
