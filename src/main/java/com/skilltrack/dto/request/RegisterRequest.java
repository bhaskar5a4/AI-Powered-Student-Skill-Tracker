package com.skilltrack.dto.request;

import com.skilltrack.enums.Role;
import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class RegisterRequest {

    @NotBlank(message = "Full name is required")
    @Size(min = 2, max = 100, message = "Name must be between 2 and 100 characters")
    private String name;

    @NotBlank(message = "Email is required")
    @Email(message = "Please provide a valid email address")
    private String email;

    @NotBlank(message = "Password is required")
    @Size(min = 6, max = 100, message = "Password must be at least 6 characters")
    private String password;

    @NotNull(message = "Role is required")
    private Role role;

    // Student-specific fields
    private Long departmentId;
    private String registrationNumber;
    private String batch;
    private Integer currentSemester;

    // Faculty-specific fields
    private String employeeId;
    private String designation;
    private String specialization;
    private String qualification;
}
