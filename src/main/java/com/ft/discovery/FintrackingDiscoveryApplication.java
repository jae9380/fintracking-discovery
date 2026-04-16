package com.ft.discovery;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;

@SpringBootApplication
@EnableEurekaServer
public class FintrackingDiscoveryApplication {

    public static void main(String[] args) {
        SpringApplication.run(FintrackingDiscoveryApplication.class, args);
    }

}
