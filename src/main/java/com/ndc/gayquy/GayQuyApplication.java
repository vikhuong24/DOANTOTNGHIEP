package com.ndc.gayquy;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class GayQuyApplication {

    public static void main(String[] args) {
        SpringApplication.run(GayQuyApplication.class, args);
    }
}
