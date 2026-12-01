package dev.marcos.sourceservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class SourceServiceApplication {

    static void main(String[] args) {
        SpringApplication.run(SourceServiceApplication.class, args);
    }

}
