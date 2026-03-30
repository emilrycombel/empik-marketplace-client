package com.empik.marketplace.exception;

public class MiraklApiException extends RuntimeException {

    private final int statusCode;
    private final String errorCode;
    private final String retryAfter;

    public MiraklApiException(int statusCode, String errorCode, String message) {
        this(statusCode, errorCode, message, null);
    }

    public MiraklApiException(int statusCode, String errorCode, String message, String retryAfter) {
        super(message);
        this.statusCode = statusCode;
        this.errorCode = errorCode;
        this.retryAfter = retryAfter;
    }

    public int getStatusCode() {
        return statusCode;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public String getRetryAfter() {
        return retryAfter;
    }

    @Override
    public String toString() {
        return "MiraklApiException{statusCode=%d, errorCode='%s', message='%s'}"
                .formatted(statusCode, errorCode, getMessage());
    }
}
