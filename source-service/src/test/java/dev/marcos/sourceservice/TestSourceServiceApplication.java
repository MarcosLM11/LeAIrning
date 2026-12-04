package dev.marcos.sourceservice;

import org.springframework.boot.SpringApplication;

public class TestSourceServiceApplication {

    static void main(String[] args) {
        SpringApplication.from(SourceServiceApplication::main)
                .with(TestcontainersConfiguration.class, StorageContainerConfiguration.class)
                .run(args);
    }

}
