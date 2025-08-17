package com.bentalla.login_register.exception;

import lombok.Getter;

@Getter
public class RoleNotFoundException  extends RuntimeException {
    private final String message;

    public RoleNotFoundException(String message) {
        super(message);
        this.message = message;
    }
}
