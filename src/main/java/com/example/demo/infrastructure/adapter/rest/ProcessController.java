package com.example.demo.infrastructure.adapter.rest;

import com.example.demo.application.usecase.ProcessDataUseCase;
import com.example.demo.domain.model.ProcessRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class ProcessController {

    private static final Logger logger = LoggerFactory.getLogger(ProcessController.class);

    private final ProcessDataUseCase processDataUseCase;

    public ProcessController(ProcessDataUseCase processDataUseCase) {
        this.processDataUseCase = processDataUseCase;
    }

    @PostMapping("/process")
    public ProcessRequest handleProcess(@RequestBody String input) {
        logger.info("Petición recibida en hilo virtual: {}", Thread.currentThread());
        long startTime = System.currentTimeMillis();
        try {
            return processDataUseCase.execute(input);
        } finally {
            long endTime = System.currentTimeMillis();
            long latency = endTime - startTime;
            logger.info("LATENCY: {}ms | Thread: {}", latency, Thread.currentThread());
        }
    }
}