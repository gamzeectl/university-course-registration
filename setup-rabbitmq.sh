
#!/bin/sh

set -eu

cd "$(dirname "$0")"

: "${RABBITMQ_PASSWORD:?Set RABBITMQ_PASSWORD first}"

echo "Starting RabbitMQ..."

docker compose up -d --wait rabbitmq

echo "Configuring integration test environment..."

if ! docker compose exec -T rabbitmq \
    rabbitmqctl list_vhosts --silent name | grep -Fxq registration-it
then
    docker compose exec -T rabbitmq \
        rabbitmqctl add_vhost registration-it
fi

docker compose exec -T rabbitmq \
    rabbitmqctl set_permissions \
    -p registration-it group8 ".*" ".*" ".*"

echo "Configuring dead letter policies..."

docker compose exec -T rabbitmq \
    rabbitmqctl set_policy \
    -p / registration-dlx \
    '^registration[.]queue$' \
    '{"dead-letter-exchange":"registration.dlx","dead-letter-routing-key":"registration.failed"}' \
    --apply-to queues

docker compose exec -T rabbitmq \
    rabbitmqctl set_policy \
    -p registration-it registration-dlx \
    '^registration[.]queue$' \
    '{"dead-letter-exchange":"registration.dlx","dead-letter-routing-key":"registration.failed"}' \
    --apply-to queues

echo "RabbitMQ setup completed successfully."
