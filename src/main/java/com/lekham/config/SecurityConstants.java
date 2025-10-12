package com.lekham.config;

public class SecurityConstants {


    public static final String[] PUBLIC_ENDPOINTS = {
            "/auth/**",
            "/users/register",
            "/users/add"

    };

    private SecurityConstants() {
        // Prevent instantiation
    }
}
