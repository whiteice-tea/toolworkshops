package com.toolworkshop;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class ToolWorkshopApplication {

    public static void main(String[] args) {
        SpringApplication.run(ToolWorkshopApplication.class, args);
    }
}
