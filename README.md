# Catalog API
### *by Joseph Dolan*

## How to Start the App

### Option 1: Run Separately
Run Postgres: `docker compose up -d db`

Run Maven: `mvn spring-boot:run`

### Option 2: Run Together
`docker compose up -d`

## Endpoint Testing
I usually use Postman to test my endpoints, but here's the equivalent cURL commands.

```bash
#GET: all products
curl -s http://localhost:8080/api/v1/products

#GET: individual product
curl -s http://localhost:8080/api/v1/products/1

#GET: search by category
curl -s http://localhost:8080/api/v1/products/category/electronics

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

#PUT: update product
curl -X PUT http://localhost:8080/api/v1/products/1 \ 
-H "Content-Type: application/json" \
-d '{ \
"name": "Test Product", \
"category": "ELECTRONICS", \
"description": "Test description", \
"unitPrice": 19.99, \
"stockQuantity": 15, \
"discontinued": false \
}'

#DELETE: product by id
curl -X DELETE http://localhost:8080/api/v1/products/7
```