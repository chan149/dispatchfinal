package com.panabo.dispatch;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class DispatchApplication {
    public static void main(String[] args) {
        SpringApplication.run(DispatchApplication.class, args);
        System.out.println("================================================");
        System.out.println("  Panabo City Emergency Dispatch System");
        System.out.println("  Server running at: http://localhost:8080");
        System.out.println("================================================");
    }
}