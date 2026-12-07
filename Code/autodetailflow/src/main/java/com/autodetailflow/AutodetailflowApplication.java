package com.autodetailflow;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class AutodetailflowApplication {

    public static void main(String[] args) {
        SpringApplication.run(AutodetailflowApplication.class, args);
    }

}