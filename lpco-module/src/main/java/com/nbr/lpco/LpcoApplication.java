package com.nbr.lpco;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.web.client.RestTemplate;

@SpringBootApplication
public class LpcoApplication {

    public static void main(String[] args) {
        SpringApplication.run(LpcoApplication.class, args);
        System.out.println("LPCO Module is running on port 8081");
    }

    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
}
