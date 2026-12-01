package com.smartxerox.queue;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class PrintQueueServiceApplication {
    public static void main(String[] args) { SpringApplication.run(PrintQueueServiceApplication.class, args); }
}
