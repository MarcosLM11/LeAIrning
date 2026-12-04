package dev.marcos.ingestionservice;

public class PermanentIngestionException extends RuntimeException {

    PermanentIngestionException(String message) {
        super(message);
    }

    PermanentIngestionException(String message, Throwable cause) {
        super(message, cause);
    }
}
