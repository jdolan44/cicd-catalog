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
-e SPRING_DATASOURCE_USERNAME=catalog_admin \
-e SPRING_DATASOURCE_PASSWORD=catalog_admin_password \
catalog-api
```