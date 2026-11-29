package com.shopstack.order.config;

import com.shopstack.common.security.JwtAuthFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Mutating endpoints require a valid Bearer token from auth-service; reads stay open. */
@Configuration
public class SecurityConfig {

    @Bean
    public FilterRegistrationBean<JwtAuthFilter> jwtAuthFilter(
            @Value("${shopstack.jwt.secret:shopstack-dev-secret-change-me-0123456789}") String secret) {
        FilterRegistrationBean<JwtAuthFilter> registration = new FilterRegistrationBean<>(new JwtAuthFilter(secret));
        registration.setOrder(1);
        return registration;
    }
}
