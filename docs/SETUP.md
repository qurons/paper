# FolioMind — provider & infrastructure setup

Fill `.env` (copy from `.env.example`). Restart the backend after changes.

## 1. Google AI (Gemini + Cloud Vision + Cloud Translation)

One Google API key can drive all three if the APIs are enabled on the same project.

1. Go to **Google Cloud Console → APIs & Services → Credentials**.
2. Create an **API key** (restrict it to your project/IP as needed).
3. **Enable APIs** for the project: *Generative Language API* (Gemini), *Cloud Vision API*,
   *Cloud Translation API*.
4. In `.env`:
   ```
   AI_PROVIDER=google
   GOOGLE_API_KEY=your_key_here
   GEMINI_MODEL=gemini-1.5-flash
   ```
5. Restart backend. The Google adapters replace the mocks automatically (no code change).

Notes:
- **OCR** uses Cloud Vision `TEXT_DETECTION` on the stored image bytes. Multi‑page **PDF** page
  rendering is a follow‑up; image files (JPEG/PNG) work now.
- **Embeddings** still use the deterministic mock (pgvector column is `vector(384)`). Switching to
  Gemini embeddings (`text-embedding-004`, 768‑dim) requires re‑sizing the column in a new migration.

### Test it
```bash
curl -s "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=$GOOGLE_API_KEY" \
  -H "Content-Type: application/json" \
  -d '{"contents":[{"parts":[{"text":"say OK"}]}]}'
```

## 2. Object storage — MinIO (docker) OR Cloudflare R2

Both are S3‑compatible and use the same `MinioObjectStorageAdapter` (just different endpoint/keys).

### Option A — MinIO via docker
```bash
cd infra/docker
docker compose up -d minio minio-init   # needs the minio image pullable (see note)
```
`.env`:
```
FOLIOMIND_STORAGE_ENABLED=true
S3_ENDPOINT=http://localhost:9000
S3_ACCESS_KEY=minioadmin
S3_SECRET_KEY=minioadmin
S3_BUCKET=foliomind-documents
S3_SECURE=false
```
> On this machine `minio/minio` is blocked by the registry (403/401). If so, use Option B, or
> download the MinIO binary and run: `minio.exe server D:\minio-data --address :9000 --console-address :9001`.

### Option B — Cloudflare R2 (recommended here)
1. **Cloudflare dashboard → R2 Object Storage → Create bucket** named `foliomind-documents`.
2. **Manage R2 API Tokens → Create API Token** (Object Read & Write). Copy **Access Key ID**,
   **Secret Access Key**, and your **Account ID**.
3. Note the **S3 endpoint**: `https://<ACCOUNT_ID>.s3.r2.cloudflarestorage.com`.
4. `.env`:
   ```
   FOLIOMIND_STORAGE_ENABLED=true
   S3_ENDPOINT=https://<ACCOUNT_ID>.s3.r2.cloudflarestorage.com
   S3_ACCESS_KEY=<access key id>
   S3_SECRET_KEY=<secret access key>
   S3_BUCKET=foliomind-documents
   S3_SECURE=true
   ```
5. Restart backend. Upload‑intent → presigned PUT → object lands in R2.

## 3. Keycloak OIDC + physical Android device

The phone must reach your PC's Keycloak. Use the PC's LAN IP (not localhost).

1. Find your PC LAN IP: `ipconfig` (e.g. `192.168.1.50`).
2. Start Keycloak with a hostname the phone can reach:
   ```bash
   cd infra/docker
   # edit docker-compose keycloak environment to add:
   #   KC_HOSTNAME: 192.168.1.50
   #   KC_HTTP_ENABLED: "true"
   docker compose up -d keycloak
   ```
   Then the realm issuer is `http://192.168.1.50:8180/realms/foliomind`.
3. Update `mobile/composeApp/src/main/kotlin/com/foliomind/core/auth/AuthConfig.kt`
   `ISSUER` to `http://192.168.1.50:8180/realms/foliomind`, and the backend `application-dev.yml`
   `issuer-uri` to the same host.
4. On the phone, open the app → **Sign in with Keycloak** → browser login (`demo`/`demo`) → returns.
5. Ensure the phone and PC are on the same Wi‑Fi and Windows Firewall allows inbound 8180/8080.

## 4. Firebase (mobile push notifications)

1. **console.firebase.google.com → Add project** "Foliomind".
2. Add an **Android app** with package `com.foliomind`; download `google-services.json` into
   `mobile/composeApp/`.
3. Enable **Cloud Messaging**; copy the **server key / service account JSON** for the backend
   `NotificationPort` implementation (FCM adapter — a follow‑up; the interface + mock exist).
4. `.env`: `FIREBASE_PROJECT_ID=...`.

## 5. Run the gated integration tests

```bash
# Postgres FTS/pgvector + worker concurrency (needs `docker compose up -d postgres`)
mvn -s maven-central-settings.xml test -Dfoliomind.postgres.it=true
# Keycloak OIDC (needs `docker compose up -d keycloak`)
mvn -s maven-central-settings.xml test -Dfoliomind.keycloak.it=true
```
