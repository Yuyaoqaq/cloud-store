package com.cy.cart;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@MapperScan("com.cy.cart.mapper")
@EnableFeignClients(basePackages = "com.cy.api.client")
public class CartApplication {
    public static void main(String[] args){
        SpringApplication.run(CartApplication.class,args);
    };
}
