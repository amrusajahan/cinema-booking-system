package com.example.cinema.common;

/** A valid request that clashes with current state (still in use, duplicate name...). Becomes a 409. */
public class ConflictException extends RuntimeException {

    private final String code;

    public ConflictException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}