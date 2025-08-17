package com.bentalla.login_register;

import io.swagger.v3.oas.annotations.ExternalDocumentation;
import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.info.License;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;

@SpringBootApplication
@OpenAPIDefinition(
        info = @Info(
                title = "Authentication microservice REST API Documentation",
                description = "Authentication microservice REST API Documentation",
                version = "v1",
                contact = @Contact(
                        name = "Mor Talla Mbaye (Bentalla)",
                        email = "tallambaye108@gmail.com",
                        url = "https://www.bentalla.com"
                ),
                license = @License(
                        name = "Apache 2.0",
                        url = "https://www.bentalla.com"
                )
        ),
        externalDocs = @ExternalDocumentation(
                description =  "Authentication  microservice REST API Documentation",
                url = "https://www.bentalla.com/swagger-ui.html"
        )
)
public class LoginRegisterApplication {

	public static void main(String[] args) {
		SpringApplication.run(LoginRegisterApplication.class, args);
	}

}
