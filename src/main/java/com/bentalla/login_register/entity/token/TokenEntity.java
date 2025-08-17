package com.bentalla.login_register.entity.token;

import lombok.Getter;
import lombok.Setter;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

@Getter
@Setter
public class TokenEntity  {
    private String token;

}
