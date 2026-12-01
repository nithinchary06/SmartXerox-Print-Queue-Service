# SmartXerox Print Queue Service

Print job orchestration and local print-agent coordination service. It validates paid orders, documents, and printer readiness; dispatches jobs; securely provides document bytes; records paper consumption; and synchronizes order lifecycle states.

## Stack
Java 17 · Spring Boot 3.4.5 · Maven · MySQL · H2 tests

## Features
- Paid-order validation
- Clean-document and SHA-256 verification
- Printer-shop ownership verification
- Printer readiness and stock check
- One print job per order (initial policy)
- Idempotent job creation
- Locked queue dispatch to avoid duplicate claims
- Print-agent API key protection
- Secure document download to local agent
- Paper consumption at print start
- Order status synchronization
- Refund initiation when printing fails

## Run
Create smartxerox_print_queue_db and configure service URLs and keys from .env.example, then run:

    mvn spring-boot:run

## API
See docs/API.md.

## Tests

    mvn clean verify
