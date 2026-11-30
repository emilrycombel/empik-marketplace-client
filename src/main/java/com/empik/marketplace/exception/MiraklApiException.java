package com.empik.marketplace.exception;

/**
 * Raised when the Mirakl API answers with a 4xx or 5xx status.
 */
public class MiraklApiException extends RuntimeException {

    private final int statusCode;
    private final String errorCode;
    private final String responseBody;

    public MiraklApiException(int statusCode, String errorCode, String message, String responseBody) {
        super("Mirakl API error %d: %s".formatted(statusCode, message));
        this.statusCode = statusCode;
        this.errorCode = errorCode;
        this.responseBody = responseBody;
    }

    public int getStatusCode() {
        return statusCode;
    }

    /** Mirakl error code when the body carries one, otherwise {@code null}. */
    public String getErrorCode() {
        return errorCode;
    }

    /** Raw response body, for diagnostics. */
    public String getResponseBody() {
        return responseBody;
    }
}
