# Acquirer Authorization Simulator

## 1. Project Summary

A Spring Boot project that simulates a payment acquirer's core authorization engine. Built to demonstrate resilient payment processing, this service receives encrypted payment requests from point-of-sale (POS) terminals, validates transaction details, and routes authorization requests to a simulated card network.

### Key Highlights
* **End-to-End Authorization Flow:** Handles JWE payload decryption, audit logging, transaction persistence, and card network routing (simulated via WireMock).
* **Distributed Idempotency & Concurrency Control:** Uses Redis TTL locking (`SETNX`) to prevent double-charging during network retries, safely polling for in-flight requests and caching approved responses while releasing locks on issuer declines.
* **Concurrent Validation:** Performs parallel merchant and card validation checks via Java 21 Virtual Threads to minimize authorization latency before contacting the card network.
* **Data Atomicity:** Uses transactional actions to ensure updates to transaction and idempotency records commit atomically when the card network responds.
* **Zero-Config Payload Encryption:** Auto-generates an ephemeral 2048-bit RSA key pair on startup and exposes the public key via REST for terminal JWE encryption.

---

## 2. Project Scope

A simplified acquirer engine focused on core authorization mechanics rather than a full payment gateway.

### In Scope
* **Authorization Flow:** Encrypted terminal request ingestion, validation, and issuer response mapping.
* **Idempotency & Locking:** Redis TTL locks to prevent double-charging and replay cached approvals.
* **Parallel Validation:** Concurrent merchant and card checks via Java 21 Virtual Threads.
* **Card Network Simulation:** Outbound authorization routing mocked via WireMock.
* **Audit & Persistence:** Request/transaction audit trails, PAN masking, and atomic finalization updates.

### Out of Scope
* **Post-Authorization:** Clearing, settlement, capture, reconciliation, and payouts.
* **Other Transaction Flows:** Refunds, voids, reversals, and chargebacks.
* **Legacy Formats:** ISO 8583 messaging (uses JSON/REST instead).
* **Enterprise Security:** Outbound network encryption, HSM key rotation, and full PCI-DSS compliance.

---

## 3. Requirements & Installation

### Prerequisites
* **Java 21+** (Required for Virtual Threads)
* **Docker Runtime:**
  * **Windows / Linux:** [Docker Desktop](https://docker.com) (with WSL 2 enabled on Windows)
  * **macOS:** [Docker Desktop](https://docker.com), OrbStack, or [Colima](https://github.com)

> **macOS Colima Setup:** Start Colima (`colima start`) and symlink the Docker socket once so Spring Boot can detect it:
> ```bash
> sudo ln -sf ~/.colima/default/docker.sock /var/run/docker.sock
> ```

### Quick Start

1. **Clone & configure environment variables**
   ```bash
   git clone <your-repo-url>
   cd <your-repo-folder>
   cp .env.example .env
   ```
   *(Default `.env` values work out of the box. If you change DB credentials after the first run, execute `docker compose down -v` to recreate the database volume.)*

2. **Run the application**
   Ensure your Docker runtime is active, then run `PaymentServiceApplication.java` from your IDE or via terminal:
   ```bash
   ./mvnw spring-boot:run
   ```
   *Spring Boot Docker Compose automatically starts **PostgreSQL**, **Redis**, and **WireMock** containers and applies Flyway database migrations.*

3. **Open the Terminal Simulator**
   Once started, open the built-in POS simulator UI in your browser:
   ```text
   http://localhost:8080/terminal-simulator/index.html
   ```

4. **Run Tests** *(Optional)*
   ```bash
   ./mvnw test
   ```
