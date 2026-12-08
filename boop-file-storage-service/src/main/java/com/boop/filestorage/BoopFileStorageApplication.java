package com.boop.filestorage;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;

@SpringBootApplication
@ComponentScan("com.boop.*")
public class BoopFileStorageApplication {

    public static void main(String[] args)
    {
        SpringApplication.run(BoopFileStorageApplication.class, args);
    }
}
