package com.lokesh.claims.dto;

import com.lokesh.claims.model.Customer;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/** Request and response shapes for the customer API. */
public final class CustomerDtos {

    private CustomerDtos() {
    }

    public record CustomerRequest(
            @NotBlank(message = "Full name is required")
            @Size(max = 100, message = "Full name must be at most 100 characters")
            String fullName,

            @NotBlank(message = "Email is required")
            @Email(message = "Email must be valid")
            String email,

            @Pattern(regexp = "^[6-9]\\d{9}$", message = "Phone must be a 10-digit Indian mobile number")
            String phone,

            @Size(max = 60, message = "City must be at most 60 characters")
            String city) {
    }

    public record CustomerResponse(
            Long id,
            String fullName,
            String email,
            String phone,
            String city,
            LocalDateTime createdAt) {

        public static CustomerResponse from(Customer c) {
            return new CustomerResponse(c.getId(), c.getFullName(), c.getEmail(),
                    c.getPhone(), c.getCity(), c.getCreatedAt());
        }
    }
}
