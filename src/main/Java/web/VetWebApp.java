package web;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;

@SpringBootApplication
@EntityScan("models")
public class VetWebApp {
    public static void main(String[] args) {
        SpringApplication.run(VetWebApp.class, args);
    }
}
