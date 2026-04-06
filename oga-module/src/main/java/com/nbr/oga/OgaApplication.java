package com.nbr.oga;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.web.client.RestTemplate;

@SpringBootApplication
public class OgaApplication {

    public static void main(String[] args) {
        SpringApplication.run(OgaApplication.class, args);
        System.out.println("OGA Module is running on port 8083");
    }

    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
}
