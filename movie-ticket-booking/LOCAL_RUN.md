# Running Frontend & Backend Locally

This guide explains how to run the Movie Ticket Booking application locally on your host machine while keeping the infrastructure services (PostgreSQL, Redis, RabbitMQ, Kafka) running in Docker.

---

## 1. Start the Docker Infrastructure Services
Since Postgres, Redis, RabbitMQ, and Kafka are fully configured inside Docker, it is easiest to keep only these stateful dependencies running in Docker while running the Java backend and React frontend locally on your machine.

To start the infrastructure services, run:
```bash
docker compose up -d postgres redis rabbitmq kafka
```

> [!NOTE]
> If you previously started the entire stack via `docker compose up -d`, you can stop only the application services using:
> ```bash
> docker compose stop backend frontend
> ```

---

## 2. Running the Backend Locally (Java / Spring Boot)
The backend is configured with local host defaults. It will automatically connect to the Docker infrastructure (Postgres on port `5433`, Redis on `6379`, RabbitMQ on `5672`, and Kafka on `9094`).

1. Open a terminal in the `backend` directory.
2. Run the application using the Maven wrapper:
   ```bash
   .\mvnw.cmd spring-boot:run
   ```
   *(On macOS/Linux, run `./mvnw spring-boot:run`)*

The backend will start and list on `http://localhost:8080`.

---

## 3. Running the Frontend Locally (React / Vite)
The React frontend uses a Vite dev server which is configured with a proxy to automatically route `/api` requests to the local backend running on `http://localhost:8080`.

1. Open a terminal in the `frontend` directory.
2. Install dependencies (if not done already):
   ```bash
   npm install
   ```
3. Run the development server:
   ```bash
   npm run dev
   ```

The frontend will start and be accessible at `http://localhost:3000`.

---

## 4. Port Configuration Details
* **PostgreSQL**: Accessible at `localhost:5433` (internal docker port 5432)
* **Redis**: Accessible at `localhost:6379`
* **RabbitMQ**: Accessible at `localhost:5672` (Management Console at `http://localhost:15672`)
* **Kafka**: Accessible at `localhost:9094` (internal client listener on 9092)
* **Spring Boot Backend**: Runs at `http://localhost:8080`
* **React Frontend**: Runs at `http://localhost:3000`
