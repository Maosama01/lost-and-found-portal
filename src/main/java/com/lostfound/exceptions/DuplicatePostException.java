package com.lostfound.exceptions;

/** Thrown when a user tries to submit a post identical to a recently created one. */
public class DuplicatePostException extends LostFoundSystemException {
    public DuplicatePostException(String message) {
        super(message, 2003);
    }
}
