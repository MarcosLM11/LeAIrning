package dev.marcos.sourceservice;

public class StorageException extends RuntimeException {

    StorageException(Throwable cause) {
        super("Object storage failed", cause);
    }
}
