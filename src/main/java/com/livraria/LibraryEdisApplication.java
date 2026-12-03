package com.livraria;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class LibraryEdisApplication {

    public static void main(String[] args) {
        SpringApplication.run(LibraryEdisApplication.class, args);
    }
}


// netstat -ano | findstr :8080
// taskkill /PID 12345 /F

// psql -U postgres -d loja
// senha