package com.api.identity;

import com.api.identity.shared.config.WebBindingRuntimeHints;
import com.api.identity.shared.config.properties.CorsProperties;
import com.api.identity.shared.config.properties.JwtConverterProperties;
import com.api.identity.shared.config.properties.JwtProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.ImportRuntimeHints;

@SpringBootApplication
@EnableConfigurationProperties({JwtProperties.class, JwtConverterProperties.class, CorsProperties.class})
@ImportRuntimeHints(WebBindingRuntimeHints.class)
public class UserApplication {
    static void main(String[] args) {
        SpringApplication.run(UserApplication.class, args);
    }
}
