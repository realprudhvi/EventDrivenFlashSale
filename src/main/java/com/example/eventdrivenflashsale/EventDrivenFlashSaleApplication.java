package com.example.eventdrivenflashsale;

import org.springframework.cache.annotation.EnableCaching;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@EnableCaching
@SpringBootApplication
public class EventDrivenFlashSaleApplication {

    public static void main(String[] args) {
        SpringApplication.run(EventDrivenFlashSaleApplication.class, args);
    }

}
