package com.shopstack.user.api;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateUserRequest(
        @NotBlank(message = "name is required") @Size(max = 100) String name,
        @Email(message = "email must be valid") @Size(max = 320) String email) {
}
