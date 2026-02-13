# Reconstrucción del Microservicio 'micro-dummy'

Esta guía proporciona todos los artefactos y pasos necesarios para reconstruir y ejecutar el microservicio `micro-dummy` desde cero.

## 1. Estructura del Proyecto

Crea la siguiente estructura de directorios:

```
.
├── src
│   ├── main
│   │   ├── java
│   │   │   └── com
│   │   │       └── example
│   │   │           └── microdummy
│   │   │               ├── adapter
│   │   │               │   └── ExternalConfigAdapter.java
│   │   │               ├── config
│   │   │               │   └── AwsConfig.java
│   │   │               ├── controller
│   │   │               │   └── ProcessController.java
│   │   │               └── MicroDummyApplication.java
│   │   └── resources
│   │       ├── application.properties
│   │       └── logback-spring.xml
│   └── test
│       └── java
├── Dockerfile
├── docker-compose.yml
├── pom.xml
└── stress_test.sh
```

## 2. Archivos de Configuración y Código

Copia el siguiente contenido en los archivos correspondientes.

### `pom.xml`

Este archivo define las dependencias del proyecto, incluyendo Spring Boot, Lombok, AWS SDK v2 y el appender de Loki.

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>3.2.5</version>
        <relativePath/>
    </parent>
    <groupId>com.example</groupId>
    <artifactId>micro-dummy</artifactId>
    <version>0.0.1-SNAPSHOT</version>
    <name>micro-dummy</name>
    <description>Dummy project for Spring Boot with Virtual Threads</description>
    <properties>
        <java.version>21</java.version>
        <aws.java.sdk.version>2.25.33</aws.java.sdk.version>
    </properties>
    <dependencies>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
        <dependency>
            <groupId>org.projectlombok</groupId>
            <artifactId>lombok</artifactId>
            <optional>true</optional>
        </dependency>
        <dependency>
            <groupId>software.amazon.awssdk</groupId>
            <artifactId>ssm</artifactId>
        </dependency>
        <dependency>
            <groupId>software.amazon.awssdk</groupId>
            <artifactId>auth</artifactId>
        </dependency>
        <dependency>
            <groupId>com.github.loki4j</groupId>
            <artifactId>loki-logback-appender</artifactId>
            <version>1.5.0</version>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>
    <dependencyManagement>
        <dependencies>
            <dependency>
                <groupId>software.amazon.awssdk</groupId>
                <artifactId>bom</artifactId>
                <version>${aws.java.sdk.version}</version>
                <type>pom</type>
                <scope>import</scope>
            </dependency>
        </dependencies>
    </dependencyManagement>
    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
                <configuration>
                    <excludes>
                        <exclude>
                            <groupId>org.projectlombok</groupId>
                            <artifactId>lombok</artifactId>
                        </exclude>
                    </excludes>
                </configuration>
            </plugin>
        </plugins>
    </build>
</project>
```

### `src/main/resources/application.properties`

Habilita los hilos virtuales de Spring Boot y configura las credenciales para LocalStack.

```properties
# Enable Virtual Threads
spring.threads.virtual.enabled=true

# AWS LocalStack Configuration
aws.endpoint=http://localhost:4566
aws.region=us-east-1
aws.accessKeyId=test
aws.secretKey=test
ssm.parameter.name=mi.config.key
loki.url=http://localhost:3100/loki/api/v1/push
```

### `src/main/resources/logback-spring.xml`

Configura el envío de logs a la consola y a Loki.

```xml
<configuration>
    <springProperty scope="context" name="lokiUrl" source="loki.url" defaultValue="http://localhost:3100/loki/api/v1/push"/>

    <appender name="STDOUT" class="ch.qos.logback.core.ConsoleAppender">
        <encoder>
            <pattern>%d{HH:mm:ss.SSS} [%thread] %-5level %logger{36} - %msg%n</pattern>
        </encoder>
    </appender>

    <appender name="LOKI" class="com.github.loki4j.logback.Loki4jAppender">
        <url>${lokiUrl}</url>
        <format>
            <label>
                <pattern>app=micro-dummy,host=${HOSTNAME},level=%level</pattern>
            </label>
            <message>
                <pattern>%d{HH:mm:ss.SSS} [%thread] %-5level %logger{36} - %msg%n</pattern>
            </message>
        </format>
    </appender>

    <root level="INFO">
        <appender-ref ref="STDOUT"/>
        <appender-ref ref="LOKI"/>
    </root>

    <logger name="com.example.microdummy" level="DEBUG" additivity="false">
        <appender-ref ref="STDOUT"/>
        <appender-ref ref="LOKI"/>
    </logger>
</configuration>
```

### `src/main/java/com/example/microdummy/MicroDummyApplication.java`

Clase principal de la aplicación Spring Boot.

```java
package com.example.microdummy;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class MicroDummyApplication {

    public static void main(String[] args) {
        SpringApplication.run(MicroDummyApplication.class, args);
    }

}
```

### `src/main/java/com/example/microdummy/config/AwsConfig.java`

Configuración del cliente de AWS SSM para conectarse a LocalStack.

```java
package com.example.microdummy.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.ssm.SsmClient;

import java.net.URI;

@Configuration
public class AwsConfig {

    @Value("${aws.endpoint}")
    private String awsEndpoint;

    @Value("${aws.region}")
    private String awsRegion;

    @Value("${aws.accessKeyId}")
    private String awsAccessKeyId;

    @Value("${aws.secretKey}")
    private String awsSecretKey;

    @Bean
    public SsmClient ssmClient() {
        return SsmClient.builder()
                .endpointOverride(URI.create(awsEndpoint))
                .region(Region.of(awsRegion))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(awsAccessKeyId, awsSecretKey)))
                .build();
    }
}
```

### `src/main/java/com/example/microdummy/adapter/ExternalConfigAdapter.java`

Adaptador para leer la configuración desde AWS SSM (a través de LocalStack).

```java
package com.example.microdummy.adapter;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.ssm.SsmClient;
import software.amazon.awssdk.services.ssm.model.GetParameterRequest;
import software.amazon.awssdk.services.ssm.model.GetParameterResponse;

@Component
@RequiredArgsConstructor
@Slf4j
public class ExternalConfigAdapter {

    private final SsmClient ssmClient;

    @Value("${ssm.parameter.name}")
    private String parameterName;

    public String getConfigValue() {
        try {
            log.debug("Fetching parameter: {}", parameterName);
            GetParameterRequest parameterRequest = GetParameterRequest.builder()
                    .name(parameterName)
                    .withDecryption(true)
                    .build();
            GetParameterResponse parameterResponse = ssmClient.getParameter(parameterRequest);
            return parameterResponse.parameter().value();
        } catch (Exception e) {
            log.error("Failed to fetch parameter '{}' from SSM", parameterName, e);
            return "default-value";
        }
    }
}
```

### `src/main/java/com/example/microdummy/controller/ProcessController.java`

Controlador con el endpoint `/api/process` para probar la concurrencia.

```java
package com.example.microdummy.controller;

import com.example.microdummy.adapter.ExternalConfigAdapter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Slf4j
public class ProcessController {

    private final ExternalConfigAdapter configAdapter;

    @PostMapping("/process")
    public ResponseEntity<String> process() {
        long startTime = System.currentTimeMillis();
        log.info("Processing request on thread: {}", Thread.currentThread());

        String configValue = configAdapter.getConfigValue();
        
        try {
            // Simular una operación de I/O bloqueante
            Thread.sleep(200);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("Thread interrupted", e);
        }

        long endTime = System.currentTimeMillis();
        long latency = endTime - startTime;
        String responseMessage = String.format("Processed in %d ms on %s with config: %s", 
                                               latency, Thread.currentThread(), configValue);
        log.info(responseMessage);
        
        return ResponseEntity.ok(responseMessage);
    }
}
```

### `Dockerfile`

Conteneriza la aplicación Java para ser usada con Docker Compose.

```dockerfile
FROM maven:3.9.6-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline
COPY src ./src
RUN mvn clean install -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/micro-dummy-0.0.1-SNAPSHOT.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java","-jar","app.jar"]
```

### `docker-compose.yml`

Orquesta los servicios de infraestructura: LocalStack, Loki y Grafana. Incluye un `setup-ssm` para crear el parámetro en LocalStack.

```yaml
version: '3.8'

services:
  app:
    build:
      context: .
    container_name: micro-dummy
    ports:
      - "8080:8080"
    environment:
      # Override properties for Docker network
      - aws.endpoint=http://localstack:4566
      - loki.url=http://loki:3100/loki/api/v1/push
    depends_on:
      setup-ssm:
        condition: service_completed_successfully

  localstack:
    image: localstack/localstack:3.5.0
    container_name: localstack
    ports:
      - "4566:4566"
    environment:
      - SERVICES=ssm

  setup-ssm:
    image: amazon/aws-cli:2.15.42
    container_name: setup-ssm
    environment:
      - AWS_ACCESS_KEY_ID=test
      - AWS_SECRET_ACCESS_KEY=test
      - AWS_DEFAULT_REGION=us-east-1
    entrypoint: >
      /bin/sh -c "
        echo 'Waiting for LocalStack...';
        sleep 5;
        aws ssm put-parameter --name 'mi.config.key' --value 'valor-secreto-123' --type 'SecureString' --endpoint-url http://localstack:4566 --overwrite;
        echo 'SSM parameter created.';
      "
    depends_on:
      - localstack

  loki:
    image: grafana/loki:3.1.0
    container_name: loki
    ports:
      - "3100:3100"
    command: -config.file=/etc/loki/local-config.yaml

  grafana:
    image: grafana/grafana:11.0.0
    container_name: grafana
    ports:
      - "3000:3000"
    environment:
      - GF_AUTH_ANONYMOUS_ENABLED=true
      - GF_AUTH_ANONYMOUS_ORG_ROLE=Admin
      - GF_INSTALL_PLUGINS=grafana-loki-datasource
```

### `stress_test.sh`

Script para realizar una prueba de carga simple sobre el endpoint `/api/process`.

```sh
#!/bin/bash

URL="http://localhost:8080/api/process"
TOTAL_REQUESTS=1000
CONCURRENT_REQUESTS=100

echo "Starting stress test with $TOTAL_REQUESTS requests ($CONCURRENT_REQUESTS at a time)..."

for (( i=1; i<=TOTAL_REQUESTS; i+=CONCURRENT_REQUESTS )); do
    echo "Sending batch starting from request $i"
    for (( j=0; j<CONCURRENT_REQUESTS; j++ )); do
        curl -X POST -s -o /dev/null "$URL" &
    done
    wait
    echo "Batch finished."
done

echo "Stress test finished."
```

## 3. Cómo Construir y Ejecutar

1.  **Asegúrate de tener la estructura de archivos correcta** como se describe en la sección 1.
2.  **Inicia toda la pila (infra y app)**: Abre una terminal en la raíz del proyecto y ejecuta:
    ```bash
    docker-compose up --build -d
    ```
    Este comando construirá la imagen de tu aplicación y luego iniciará todos los servicios definidos en `docker-compose.yml`. El `-d` lo ejecuta en segundo plano.

3.  **Ejecuta la prueba de carga**: Dale permisos de ejecución al script y lánzalo.
    ```bash
    chmod +x stress_test.sh
    ./stress_test.sh
    ```

4.  **Observa los resultados**:
    *   **Logs en Loki**: Ve a Grafana en `http://localhost:3000`.
        *   Navega a `Explore` en el menú de la izquierda.
        *   Selecciona el datasource `loki` en la parte superior.
        *   Usa la query `{app="micro-dummy"}` y ejecuta la consulta para ver los logs de tu aplicación. Notarás que los logs muestran diferentes hilos virtuales (`VirtualThread[#ID]...`) gestionando las peticiones concurrentes.
    *   **Logs de la aplicación en la terminal**: Si quieres ver los logs en tiempo real, puedes ejecutar:
        ```bash
        docker-compose logs -f app
        ```
        
## 4. Limpieza

Para detener y eliminar todos los contenedores, redes y volúmenes creados, ejecuta:

```bash
docker-compose down -v
```
