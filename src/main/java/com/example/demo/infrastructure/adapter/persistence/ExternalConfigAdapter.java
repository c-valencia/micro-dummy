package com.example.demo.infrastructure.adapter.persistence;

import com.example.demo.domain.ports.ExternalConfigPort;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;

@Component
public class ExternalConfigAdapter implements ExternalConfigPort {

    private static final String LOCALSTACK_URL = "http://localhost:4566";
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public ExternalConfigAdapter() {
        this.httpClient = HttpClient.newHttpClient();
        this.objectMapper = new ObjectMapper();
    }

    @Override
    public String getValue(String key) {
        try {
            var requestBodyMap = Map.of("Name", key);
            var requestBody = objectMapper.writeValueAsString(requestBodyMap);

            var request = HttpRequest.newBuilder()
                .uri(URI.create(LOCALSTACK_URL))
                .header("Content-Type", "application/x-amz-json-1.1")
                .header("X-Amz-Target", "AmazonSSM.GetParameter")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

            var response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) {
                var responseJson = objectMapper.readTree(response.body());
                return responseJson.path("Parameter").path("Value").asText();
            } else {
                // Log error properly in a real application
                System.err.println("Error from LocalStack. Status: " + response.statusCode());
                System.err.println("Response Body: " + response.body());
                return "ERROR_FROM_AWS_EMULATOR";
            }

        } catch (Exception e) {
            // Log exception properly in a real application
            e.printStackTrace();
            return "ERROR AL CONECTAR CON AWS EMULADO";
        }
    }
}
