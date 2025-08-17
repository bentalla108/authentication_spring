package com.bentalla.login_register.event;


import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class UserDeletionEvent {
    private final Long userId;
    private final String username;
}