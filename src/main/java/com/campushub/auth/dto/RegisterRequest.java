package com.campushub.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Request payload for account registration.
 *
 * @param fullName display name of the user
 * @param email email address
 * @param password raw password to be encoded
 * @param phone optional phone number
 * @param department optional department name
 * @param year optional academic year
 */
public record RegisterRequest(
        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 150, message = "Full name must be between 2 and 150 characters")
        String fullName,

        @NotBlank(message = "Email is required")
        @Email(message = "Email must be valid")
        @Size(max = 255, message = "Email must be at most 255 characters")
        String email,

        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 72, message = "Password must be between 8 and 72 characters")
        String password,

        @Size(max = 20, message = "Phone must be at most 20 characters")
        @Pattern(regexp = "^[+0-9\\-()\\s]*$", message = "Phone must contain only valid characters")
        String phone,

        @Size(max = 100, message = "Department must be at most 100 characters")
        String department,

        @Size(max = 50, message = "Year must be at most 50 characters")
        String year
) {
}