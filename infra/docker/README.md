# FolioMind — local infrastructure

Start PostgreSQL and MinIO for backend development:

```bash
docker compose up -d
```

- PostgreSQL: `localhost:5432` (db/user/password: `foliomind`)
- MinIO API: `localhost:9000` · Console: `localhost:9001` (`minioadmin`/`minioadmin`)

The `minio-init` service creates the `foliomind-documents` bucket automatically.

Then run the backend with the dev profile:

```bash
cd ../../backend
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

> Redis is intentionally omitted until justified for cache/rate-limiting (docs 03 §3).
