package com.coursoin.hms;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class CoursoinApplication {

    public static void main(String[] args) {
        SpringApplication.run(CoursoinApplication.class, args);
    }
}