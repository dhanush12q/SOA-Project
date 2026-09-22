package com.wallet.soa.transaction.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI transactionServiceOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Transaction Service API")
                        .description("Money Transfer Orchestrator with Resilience4j Circuit Breaker and Idempotency")
                        .version("1.0.0")
                        .contact(new Contact().name("SOA Financial Systems").email("support@wallet.soa.com"))
                        .license(new License().name("Apache 2.0")));
    }
}
