package com.example.demo.domain.model;

import java.time.LocalDateTime;
import java.util.Objects;

public record ProcessRequest(String id, String data, LocalDateTime createdAt) {
    public ProcessRequest {
        Objects.requireNonNull(data, "El campo 'data' no puede ser nulo");
    }
}