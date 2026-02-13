package com.example.demo.application.usecase;

import com.example.demo.domain.model.ProcessRequest;
import com.example.demo.domain.ports.ExternalConfigPort;
import java.time.LocalDateTime;
import java.util.UUID;

public class ProcessDataUseCase {

    private final ExternalConfigPort configPort;

    public ProcessDataUseCase(ExternalConfigPort configPort) {
        this.configPort = configPort;
    }

    public ProcessRequest execute(String inputData) {
        System.out.println(">>> EJECUTANDO EN: " + Thread.currentThread());
        // 1. Creamos el objeto ProcessRequest inicial
        var initialRequest = new ProcessRequest(
            UUID.randomUUID().toString(),
            inputData, // Usamos el input original
            LocalDateTime.now()
        );

        // 2. Usamos Pattern Matching for switch para procesar el request
        return switch (initialRequest) {
            // 3. Caso para datos que contienen "AWS", con una guarda (when) y deconstrucción
            case ProcessRequest(String id, String data, var createdAt) when data.toUpperCase().contains("AWS") -> {
                String externalVal = configPort.getValue("aws.specific.key"); // Clave específica para AWS
                String message = String.format("PROCESADO [ESPECIAL AWS]: %s | CONFIG: %s", data, externalVal);
                // Usamos yield para devolver el nuevo ProcessRequest desde el bloque del switch
                yield new ProcessRequest(id, message, createdAt);
            }
            // 4. Caso por defecto para cualquier otro dato
            case ProcessRequest(String id, String data, var createdAt) -> {
                String externalVal = configPort.getValue("mi.config.key");
                String message = String.format("DATO: %s | DESDE CLOUD: %s", data.toUpperCase(), externalVal);
                yield new ProcessRequest(id, message, createdAt);
            }
        };
    }
}
