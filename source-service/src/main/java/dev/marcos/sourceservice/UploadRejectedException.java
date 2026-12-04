package dev.marcos.sourceservice;

public class UploadRejectedException extends RuntimeException {

    UploadRejectedException(String message) {
        super(message);
    }
}
