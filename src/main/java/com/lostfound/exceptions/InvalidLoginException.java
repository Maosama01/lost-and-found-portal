package com.lostfound.exceptions;

/** Thrown when login credentials are invalid or account is inactive. */
public class InvalidLoginException extends LostFoundSystemException {
    public InvalidLoginException(String message, int errorCode) {
        super(message, errorCode);
    }
}
