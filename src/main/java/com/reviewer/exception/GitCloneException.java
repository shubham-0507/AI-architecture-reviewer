package com.reviewer.exception;

public class GitCloneException extends RuntimeException {

    public GitCloneException(String message, Throwable cause) {
        super(message, cause);
    }

    public GitCloneException(String message) {
        super(message);
    }
}
