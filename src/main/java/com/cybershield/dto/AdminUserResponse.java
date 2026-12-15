
package com.cybershield.dto;

import java.time.LocalDateTime;
import java.util.List;

public record AdminUserResponse(
        Long id,
        String firstName,
        String lastName,
        String email,
        Boolean active,
        List<String> roles,
        LocalDateTime createdAt
) {
}
