package com.seer.service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "com.seer")
public class SOAPServer {
    public static void main(String[] args) {
        SpringApplication.run(SOAPServer.class, args);
    }
}