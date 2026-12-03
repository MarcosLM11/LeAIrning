package dev.marcos.notebookservice;

import org.springframework.boot.SpringApplication;

public class TestNotebookServiceApplication {

    public static void main(String[] args) {
        SpringApplication.from(NotebookServiceApplication::main).with(TestcontainersConfiguration.class).run(args);
    }

}
