# Development Guide — StockFlow

## Prerequisites
- **Java 21** (OpenJDK 21 LTS)
  - On this macOS workstation, Java 25 is default; switch shell to Java 21:
    ```bash
    export JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home
    export PATH="$JAVA_HOME/bin:$PATH"
    java -version
    ```
- **Maven 3.9+**
- **Node.js 20+** and **npm 10+**
- **Docker** and **Docker Compose**

## Environment Configuration
Copy `.env.example` to `.env` inside `stockflow/`:
```bash
cp .env.example .env
```
Generate a secure Base64-encoded JWT secret (at least 32 random bytes):
```bash
openssl rand -base64 48
```

## Running the Full Stack via Docker Compose
```bash
cd stockflow
docker compose up --build -d
docker compose ps
```
Check health endpoints:
- Eureka: `http://localhost:8761`
- AuthService: `http://localhost:8081/actuator/health`
- API Gateway: `http://localhost:8080/actuator/health`

## Running Services Individually (Local Dev)
1. Start MySQL, Kafka, and Redis:
   ```bash
   docker compose up -d mysql kafka redis
   ```
2. Start Discovery Server:
   ```bash
   cd backend
   mvn -pl discovery-server spring-boot:run
   ```
3. Start AuthService (with env vars set or sourced from `.env`):
   ```bash
   set -a && source ../.env && set +a
   mvn -pl auth-service spring-boot:run
   ```
4. Start API Gateway:
   ```bash
   set -a && source ../.env && set +a
   mvn -pl api-gateway spring-boot:run
   ```
5. Start React Frontend:
   ```bash
   cd ../frontend
   npm install
   npm run dev
   ```
Open `http://localhost:5173` and log in using `INITIAL_ADMIN_EMAIL` / `INITIAL_ADMIN_PASSWORD` from `.env`.

## Running Tests
```bash
# Backend
cd stockflow/backend
mvn test

# Frontend
cd stockflow/frontend
npm run typecheck
npm run lint
npm run test
npm run build
```

## Troubleshooting
- **`Unsupported class file major version` / ByteBuddy errors**: Ensure `JAVA_HOME` points to OpenJDK 21, not 24/25.
- **`JWT_SECRET must be at least 256 bits`**: Generate a 48-byte Base64 secret with `openssl rand -base64 48`.
- **Eureka not showing services**: Confirm `discovery-server` is healthy on port `8761` before starting `auth-service` and `api-gateway`.
- **Cookie not sent on refresh in local dev**: Ensure requests go through the Vite dev proxy (`http://localhost:5173/api`) or matching origin with `withCredentials: true`.
- **Port already in use**: Check with `lsof -i :8080` / `:8081` / `:8761` / `:3306`.
