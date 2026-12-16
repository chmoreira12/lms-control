# Local infrastructure — phase 02 (partial)

The Compose file currently provisions four PostgreSQL 17.6 containers and a Kafka 4.0.0 single-node KRaft broker with a topic initialization job. Moodle and applications are not yet included. Pins follow the Payment Engine baseline; verify patch/security compatibility before any deployment. This is a local development configuration, not a production deployment.

## Setup
Prerequisites: Docker Engine and Compose v2. Copy the example and fill in unique random nonempty passwords for each service in the ignored .env file. Never commit that file.

```sh
cp .env.example .env
# Edit .env to set all four passwords before continuing.
docker compose config --quiet
docker compose up -d
docker compose ps -a
docker compose logs kafka-init
docker compose exec kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server kafka:29092 --list
```

Expected: four healthy PostgreSQL containers, healthy broker, kafka-init exits 0 and the six explicit topics exist. These are expected results, not observed results.

| Database service | Host port | Database |
|---|---|---|
| identity-db | 15433 | lms_identity |
| academic-db | 15434 | lms_academic |
| batch-db | 15435 | lms_batch |
| audit-db | 15436 | lms_audit |

Host endpoints bind only to 127.0.0.1. From containers, use service DNS and port 5432. Kafka host endpoint localhost:19092; internal endpoint kafka:29092. Kafka local PLAINTEXT and replication factor 1 are not production settings. Topics follow the draft event contracts; DLT provisioning does not implement retry/recovery.

Stop without removing volumes: `docker compose down`. Only for intentional deletion of disposable local data, `docker compose down -v` destroys database and Kafka volumes.

## Study by commit
- Database: container isolation, separate credentials, Database per Service, persistent volumes and health checks.
- Kafka: KRaft, internal versus host listeners, explicit topic provisioning, partitions, local replication and DLT preparation.
- Next: Moodle setup and fixtures, then container validation. Docker/Podman not available in the authoring environment; all runtime checks are pending.
