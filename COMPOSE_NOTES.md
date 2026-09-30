## Compose Notes

### Startup verification (sequence of events):
- Both containers and the network show "created" status.
- The DB container displays "waiting" while it is being started up.
- The DB container displays "started" briefly, then displays "healthy" (verifying the health check).
- The spring app container only displays "started" after the health check.

### The stack:
- Startup: `docker compose up -d`
- Shutdown: `docker compose down`
- Shutdown including volume: `docker compose down -v`

### Test the container is communicating with postgres:
1. Startup the app.
2. POST a new product
```bash
#POST: add product
curl -X POST http://localhost:8080/api/v1/products \
-H "Content-Type: application/json" \
-d '{ \
"name":"Test Product", \
"category":"ELECTRONICS", \
"description":"Test description" \
,"unitPrice":10.99, \
"stockQuantity":500, \
"discontinued":false \
}'
```
3. Restart the app container.
```bash
docker restart catalog-spring-app
```

4. Verify the new product has been added.
```bash
#GET: all products
curl -s http://localhost:8080/api/v1/products
```