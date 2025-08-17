package com.bentalla.login_register.dto;


import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class UserSummaryDto {
    private Long id;
    private String username;
    private String email;
    private boolean active;
}
