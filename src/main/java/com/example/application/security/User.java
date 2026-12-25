package com.example.application.security;

import java.util.Optional;

public record User(String username, String role, Optional<String> imageUrl, Optional<String> name) {
}
