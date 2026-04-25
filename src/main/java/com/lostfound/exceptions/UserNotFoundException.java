package com.lostfound.exceptions;

/** Thrown when a requested user cannot be found in the repository. */
public class UserNotFoundException extends LostFoundSystemException {
    public UserNotFoundException(String message) {
        super(message, 2005);
    }
}
