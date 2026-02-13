#!/bin/bash

# --- Variables de Configuración ---
TOTAL_REQUESTS=1000
BATCH_SIZE=100
SLEEP_BETWEEN_BATCHES=0.5
URL="http://localhost:8080/api/process"
JSON_PAYLOAD='{"data": "Stress Test Virtual Threads"}'

# Contador para las ráfagas
BATCH_COUNT=0

# --- Función de Envío ---
# Envía una petición POST al endpoint especificado.
# Se redirige la salida a /dev/null para no saturar la terminal.
send_request() {
  curl -s -o /dev/null -w "%{http_code}" -X POST -H "Content-Type: application/json" -d "$JSON_PAYLOAD" "$URL"
}

echo "🚀 Iniciando prueba de carga sobre $URL..."

# --- Lógica de Bucle por Ráfagas ---
for (( i=1; i<=TOTAL_REQUESTS; i++ )); do
  # Enviar petición en segundo plano
  send_request &

  # Si hemos alcanzado el tamaño de la ráfaga, hacemos una pausa
  if (( i % BATCH_SIZE == 0 )); then
    BATCH_COUNT=$((BATCH_COUNT + 1))
    echo "[Ráfaga ${BATCH_COUNT}] Enviando ${BATCH_SIZE} peticiones..."
    sleep $SLEEP_BETWEEN_BATCHES
  fi
done

# --- Finalización ---
echo "⏳ Esperando a que todas las peticiones en segundo plano finalicen..."
wait

echo "✅ Ataque completado. ${TOTAL_REQUESTS} peticiones enviadas."
echo "👀 Revisa la observabilidad en Grafana para analizar el impacto."
