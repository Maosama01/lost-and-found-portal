package com.lostfound.exceptions;

/** Thrown when a registration attempt uses a username or email that already exists. */
public class DuplicateUserException extends LostFoundSystemException {
    public DuplicateUserException(String message) {
        super(message, 2007);
    }
}
