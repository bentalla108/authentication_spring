package com.bentalla.login_register.exception;

public class UserAlreadyExistsException  extends RuntimeException {

    private final String message;

    public UserAlreadyExistsException(String message) {
        super(message);
        this.message = message;
    }

    public String getMessage() {
        return message;
    }
}
