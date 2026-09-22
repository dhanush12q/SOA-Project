package com.wallet.soa.notification.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI notificationServiceOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Notification Service API")
                        .description("Real-time Event Notification and Journal Microservice")
                        .version("1.0.0")
                        .contact(new Contact().name("SOA Financial Systems").email("support@wallet.soa.com"))
                        .license(new License().name("Apache 2.0")));
    }
}
