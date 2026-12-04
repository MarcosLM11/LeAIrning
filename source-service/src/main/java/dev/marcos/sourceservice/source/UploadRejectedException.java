package dev.marcos.sourceservice.source;

public class UploadRejectedException extends RuntimeException {

    UploadRejectedException(String message) {
        super(message);
    }
}
