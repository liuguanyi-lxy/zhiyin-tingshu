# Zhiyin Tingshu - Distributed Audiobook Platform

![Java](https://img.shields.io/badge/Java-17-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.0.5-6DB33F)
![Vue](https://img.shields.io/badge/Vue-3.5-4FC08D)
![Vite](https://img.shields.io/badge/Vite-5.4-646CFF)

Zhiyin Tingshu is a microservice-based audiobook platform with user, album, search, order,
payment, account, comment, and dispatch capabilities.

## Frontends

- `tingshu-web/`: the active Vue 3 + Vite + Pinia + Vant H5 application
- `mp-weixin/`: historical compiled uni-app WeChat Mini Program output, retained for reference

The Mini Program source code is not preserved in this repository.

## Backend

The backend is a Maven multi-module Spring Cloud Alibaba project:

- Gateway: Spring Cloud Gateway
- Service discovery/configuration: Nacos
- Persistence: MySQL 8.0 and MyBatis-Plus
- Cache: Redis and Redisson
- Messaging: RabbitMQ
- Search/logging: Elasticsearch
- Transactions: Seata
- Scheduling: XXL-JOB
- CDC: Canal
- API documentation: Knife4j
- Object storage/VOD: MinIO and Tencent Cloud VOD

### Main modules

| Module | Port | Storage |
|---|---:|---|
| `server-gateway` | 8500 | - |
| `service-album` | 8501 | `tingshu_album` |
| `service-search` | 8502 | Elasticsearch |
| `service-user` | 8503 | `tingshu_user` |
| `service-order` | 8504 | `tingshu_order` |
| `service-account` | 8505 | `tingshu_account` |
| `service-payment` | 8506 | `tingshu_payment` |
| `service-comment` | 8508 | MongoDB |
| `service-dispatch` | 8509 | `tingshu_dispatch` |

## Requirements

- JDK 17
- Maven
- Node.js and npm
- Nacos, MySQL, Redis, RabbitMQ, Elasticsearch, MongoDB, and other infrastructure described in `README.md`

## Run the backend

```bash
mvn clean compile
mvn -pl server-gateway spring-boot:run
mvn -pl service/service-album spring-boot:run
```

The services require Nacos and the relevant infrastructure to be available.
Actual data-source credentials and third-party secrets are managed through Nacos or environment variables,
not committed to the repository.

## Run the H5 frontend

```bash
cd tingshu-web
npm install
npm run dev
npm run build
npm run preview
```

Configure the gateway address in `tingshu-web/src/config/confjg.js`.

## Tests

```bash
mvn -q test
npm run build
```

## Architecture notes

- The gateway uses `AuthGlobalFilter` for default-deny authentication with a route allowlist.
- Service APIs use `@LoginVerification` and `AuthContextHolder` for request-user context.
- Redis caching, Redisson locks, Bloom filters, and Canal cache invalidation protect hot album data.
- RabbitMQ plus Redis correlation records support reliable message delivery and delayed order cancellation.
- Elasticsearch provides album search and ranking data.
- Gateway and service requests carry a shared `X-Request-Id` trace ID for ELK log correlation.

For the full Chinese documentation, architecture diagrams, operational guides, and interview notes,
see [README.md](README.md) and the [docs](docs/) directory.
