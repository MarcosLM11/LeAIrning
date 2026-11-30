package dev.marcos.notebookservice.notebook;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;
import java.util.UUID;

@ResponseStatus(HttpStatus.NOT_FOUND)
class NotebookNotFoundException extends RuntimeException {

    NotebookNotFoundException(UUID id) {
        super("Notebook " + id + " not found");
    }

}
