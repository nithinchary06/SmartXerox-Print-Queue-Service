package com.smartxerox.queue.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class QueueSecurityConfig {
    @Bean
    SecurityFilterChain queueSecurityFilterChain(HttpSecurity http,
            @Value("${smartxerox.security.admin-key:}") String adminKey,
            @Value("${smartxerox.security.agent-key:}") String agentKey) throws Exception {
        http.csrf(csrf -> csrf.disable()).httpBasic(basic -> basic.disable()).formLogin(form -> form.disable())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
            .addFilterBefore(new QueueAdminKeyFilter(adminKey), UsernamePasswordAuthenticationFilter.class)
            .addFilterBefore(new PrintAgentKeyFilter(agentKey), UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}
