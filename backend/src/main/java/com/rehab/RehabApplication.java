package com.rehab;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

import com.rehab.config.RehabProperties;

@SpringBootApplication
@EnableScheduling
@EnableConfigurationProperties(RehabProperties.class)
public class RehabApplication {
    public static void main(String[] args) {
        SpringApplication.run(RehabApplication.class, args);
    }
}
