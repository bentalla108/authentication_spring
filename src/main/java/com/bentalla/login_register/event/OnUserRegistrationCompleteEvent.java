package com.bentalla.login_register.event;

import com.bentalla.login_register.entity.UserEntity;
import lombok.Setter;
import org.springframework.context.ApplicationEvent;
import org.springframework.web.util.UriComponentsBuilder;

@Setter
public class OnUserRegistrationCompleteEvent extends ApplicationEvent {
    private transient UriComponentsBuilder redirectUrl;
    private UserEntity user;

    public OnUserRegistrationCompleteEvent(UserEntity user, UriComponentsBuilder redirectUrl) {
        super(user);
        this.user = user;
        this.redirectUrl = redirectUrl;
    }


}
