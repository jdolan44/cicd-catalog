## Docker Notes

- My Laptop OS: Windows
- Final image size: 234MB. 
  - I used a tool called GraalVM to reduce the jar file down to a native executable. 
  - The final base image is a "distroless" version of Debian, provided by Google. This image contains only the executable and what is required to run it.
- I considered using a slightly different JRE (eclipse-temurin has many different strands) but all of them sat at around ~400MB on Windows.

### Build command: 
```bash
docker build -t catalog-api .
```

### Run command:
```bash
docker run -d \
--name catalog-api \
-p 8080:8080 \
-e SPRING_DATASOURCE_URL=jdbc:postgresql://host.docker.internal:5432/catalogdb \
-e SPRING_DATASOURCE_USERNAME \
-e SPRING_DATASOURCE_PASSWORD \
catalog-api
```

Export `SPRING_DATASOURCE_USERNAME` and `SPRING_DATASOURCE_PASSWORD` in your shell before using this command. Running the app directly also requires `SPRING_DATASOURCE_URL`.

For Docker Compose, copy `.env.example` to `.env`, set a strong unique password, then run `docker compose up --build`. Compose reads `.env` automatically and supplies the database settings to both services. Keep `.env` private; it is excluded from Git and Docker builds.

For an existing `pgdata` volume, update the PostgreSQL user's password to match `.env` before restarting the app. `POSTGRES_PASSWORD` only initializes the password for a new database; changing it does not rotate an existing database password.
