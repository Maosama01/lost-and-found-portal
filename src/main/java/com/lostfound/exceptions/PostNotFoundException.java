package com.lostfound.exceptions;

/** Thrown when a requested post cannot be found in the repository. */
public class PostNotFoundException extends LostFoundSystemException {
    public PostNotFoundException(String message, int errorCode) {
        super(message, errorCode);
    }
}
