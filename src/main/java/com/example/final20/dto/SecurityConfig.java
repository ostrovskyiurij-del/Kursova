package com.example.final20.dto;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/admin/unlock",
                                "/admin/create-pin",
                                "/admin/forgot-pin",
                                "/admin/reset-pin",
                                "/admin/send-reset-link",
                                "/admin/reset-pin-form",
                                "/admin/reset-pin-email",
                                "/admin/lock",
                                "/admin/lock-complete",
                                "/admin/change-recovery-code-form",
                                "/admin/verify-email",
                                "admin/dashboard"
                        ).permitAll()
                        .requestMatchers("/admin/**").access((authContext, request) -> {
                            var session = request.getRequest().getSession(false);
                            boolean allowed = session != null && Boolean.TRUE.equals(session.getAttribute("adminUnlocked"));
                            return new AuthorizationDecision(allowed);
                        })
                        .anyRequest().permitAll()
                )
                .exceptionHandling(ex -> ex
                        .accessDeniedHandler((request, response, accessDeniedException) -> {
                            response.sendRedirect("/admin/unlock");
                        })
                )
                .formLogin(AbstractHttpConfigurer::disable)
                .csrf(AbstractHttpConfigurer::disable);

        return http.build();
    }

}
