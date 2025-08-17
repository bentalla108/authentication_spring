package com.bentalla.login_register.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.EXPECTATION_FAILED)
public class JwtTokenException extends  RuntimeException {

    private String token;
     final String message;

    public JwtTokenException(String token, String message) {
        super(String.format("Couldn't refresh token for [%s]: [%s])", token, message));
        this.token = token;
        this.message = message;
    }
    public JwtTokenException( String message) {
        super( message);
        this.message = message;
    }
}
