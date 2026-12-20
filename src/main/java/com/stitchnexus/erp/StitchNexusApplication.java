package com.stitchnexus.erp;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class StitchNexusApplication {
    public static void main(String[] args) {
        SpringApplication.run(StitchNexusApplication.class, args);
    }
}
