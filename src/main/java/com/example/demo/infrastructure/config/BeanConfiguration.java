package com.example.demo.infrastructure.config;

import com.example.demo.application.usecase.ProcessDataUseCase;
import com.example.demo.domain.ports.ExternalConfigPort;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class BeanConfiguration {

    @Bean
    public ProcessDataUseCase processDataUseCase(ExternalConfigPort configPor) {
        return new ProcessDataUseCase(configPor);
    }
}