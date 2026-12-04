package dev.marcos.ingestionservice.ingestion;

public class PermanentIngestionException extends RuntimeException {

    public PermanentIngestionException(String message) {
        super(message);
    }

    public PermanentIngestionException(String message, Throwable cause) {
        super(message, cause);
    }
}
