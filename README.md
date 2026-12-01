# SmartXerox Print Queue Service

Print job orchestration and local print-agent coordination service. It validates paid orders, documents, printer readiness, queues jobs, dispatches jobs to agents, tracks status, and records paper consumption.

## Stack
Java 17 · Spring Boot 3.4.5 · Maven · MySQL · H2 tests

## Run
Create smartxerox_print_queue_db, configure .env.example, then run:

    mvn spring-boot:run

## API
See docs/API.md.

## Tests

    mvn clean verify
