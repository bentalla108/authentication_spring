package com.bentalla.login_register.event;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;
import org.springframework.security.authentication.event.LogoutSuccessEvent;

import java.time.Instant;
import java.util.Date;

@Getter
public class OnUserLogoutSuccessEvent  extends ApplicationEvent {
    private final String userEmail;
    private final String token;
    private final Date eventTime;

    public OnUserLogoutSuccessEvent(String userEmail, String token ) {
        super(userEmail);
        this.userEmail = userEmail;
        this.token = token;
        this.eventTime = Date.from(Instant.now());
    }

}
