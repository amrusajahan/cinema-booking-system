package com.example.cinema.common;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;

/** The ONE error shape every failing endpoint returns. Null fields are omitted from the JSON. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiError(
        Instant timestamp,
        int status,
        String code,                        // stable, machine-readable: the UI branches on this
        String message,                     // human-readable, safe to show
        String path,
        Map<String, String> fieldErrors,    // only for validation failures
        List<Long> seatIds) {               // only for seat conflicts

    public static ApiError of(HttpStatus status, String code, String message, String path) {
        return new ApiError(Instant.now(), status.value(), code, message, path, null, null);
    }

    public ApiError withFieldErrors(Map<String, String> fieldErrors) {
        return new ApiError(timestamp, status, code, message, path, fieldErrors, seatIds);
    }

    public ApiError withSeatIds(List<Long> seatIds) {
        return new ApiError(timestamp, status, code, message, path, fieldErrors, seatIds);
    }
}