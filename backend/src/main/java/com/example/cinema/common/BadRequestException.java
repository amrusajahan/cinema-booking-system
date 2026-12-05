package com.example.cinema.common;

/** A request that is well-formed JSON but breaks a rule validation annotations can't express. Becomes a 400. */
public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) {
        super(message);
    }
}