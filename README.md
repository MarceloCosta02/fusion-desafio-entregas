# Entregas API — projeto do desafio

Spring Boot 3.4, Java 17, arquitetura hexagonal simplificada
(`domain`, `application`, `adapter/in`, `adapter/out`), H2 em memória.

Endpoints existentes:
- `POST /entregas` — cria (JSON: `cliente`, `volumes`, `total`)
- `GET /entregas` — lista com volumes
- `POST /entregas/{id}/aprovar` — aprova; 404 se não existir

Rodar: `mvn test` (testes) ou `mvn spring-boot:run` (porta 8080).
