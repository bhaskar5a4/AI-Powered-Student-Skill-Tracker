package com.skilltrack.dto.response;

import com.skilltrack.enums.Role;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AuthResponse {

    private String token;
    private String tokenType;
    private Long id;
    private String name;
    private String email;
    private Role role;
    private String message;
}
