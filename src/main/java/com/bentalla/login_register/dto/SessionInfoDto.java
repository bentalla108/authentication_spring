package com.bentalla.login_register.dto;


import lombok.Builder;
import lombok.Data;
import java.time.Instant;

@Data
@Builder
public class SessionInfoDto {
    private Long tokenId;
    private Instant createdAt;
    private Instant lastUsedAt;
    private Instant expiresAt;
    private Long refreshCount;
    private String deviceInfo;
    private String ipAddress;
}