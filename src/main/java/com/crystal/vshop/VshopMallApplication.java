package com.crystal.vshop;

import org.springframework.beans.factory.annotation.Configurable;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@Configurable
public class VshopMallApplication {

    public static void main(String[] args){
        SpringApplication.run(VshopMallApplication.class, args);
    }

}
