package dev.marcos.sourceservice.storage;

public class StorageException extends RuntimeException {

    StorageException(Throwable cause) {
        super("Object storage failed", cause);
    }
}
