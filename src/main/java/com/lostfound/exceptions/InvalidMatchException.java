package com.lostfound.exceptions;

/** Thrown when an illegal operation is attempted on a Match (e.g., confirm by non-party). */
public class InvalidMatchException extends LostFoundSystemException {
    public InvalidMatchException(String message, int errorCode) {
        super(message, errorCode);
    }
}
