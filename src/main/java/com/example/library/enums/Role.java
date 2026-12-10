package com.example.library.enums;

public enum Role {
    ROLE_USER,
    ROLE_ADMIN;

    // Helper to get string value if needed, though name() works for "ROLE_USER"
    // etc.
    // If we want simpler usage in annotations, we might keep using strings from
    // here or use SPEL with this Enum.
    // For specific security matchers, Spring often takes strings.
}
