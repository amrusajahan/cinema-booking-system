package com.example.cinema.auth;

import java.util.List;

public record MeResponse(String username, List<String> roles) { }