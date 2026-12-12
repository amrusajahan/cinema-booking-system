package com.example.cinema.movie;

public final class PosterUrls {

    private PosterUrls() { }

    /** A relative URL (the frontend prefixes its API base), or null when the movie has no poster. */
    public static String of(String posterKey) {
        return posterKey == null ? null : "/api/posters/" + posterKey;
    }
}