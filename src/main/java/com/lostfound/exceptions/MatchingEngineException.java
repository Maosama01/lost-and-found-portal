package com.lostfound.exceptions;

/** Thrown when the MatchingEngine encounters an unrecoverable error. */
public class MatchingEngineException extends LostFoundSystemException {
    public MatchingEngineException(String message, Throwable cause) {
        super(message, 2006, cause);
    }
}
