package com.seatsaver;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class SeatSaverApplication {

    public static void main(String[] args) {
        SpringApplication.run(SeatSaverApplication.class, args);
    }
}
