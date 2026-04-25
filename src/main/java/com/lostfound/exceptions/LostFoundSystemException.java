package com.lostfound.exceptions;

/**
 * Base checked exception for all Lost & Found system errors.
 * Error code range: 2000–2006.
 */
public class LostFoundSystemException extends Exception {

    private final int errorCode;

    public LostFoundSystemException(String message, int errorCode) {
        super(message);
        this.errorCode = errorCode;
    }

    public LostFoundSystemException(String message, int errorCode, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }

    /** Returns the numeric error code for logging. */
    public int getErrorCode() { return errorCode; }

    @Override
    public String toString() {
        return "[" + errorCode + "] " + getMessage();
    }
}
