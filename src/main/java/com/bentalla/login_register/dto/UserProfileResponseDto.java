
// UserProfileResponse.java
package com.bentalla.login_register.dto;

import lombok.Builder;
import lombok.Data;
import java.time.Instant;
import java.util.List;

@Data
@Builder
public class UserProfileResponseDto {
    private Long id;
    private String username;
    private String email;
    private boolean emailVerified;
    private boolean active;
    private List<String> roles;
    private Instant createdAt;
    private Instant updatedAt;
}
