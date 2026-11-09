# Catalog API
### *by Joseph Dolan*

## Assignment 5 Notes to self:

### How I installed cloud-provider-kind:0.12

I first installed the v0.12 binary [here](https://github.com/kubernetes-sigs/cloud-provider-kind/releases/tag/v0.12.0) and saved it to my user directory in WSL Ubuntu. Then I ran the following:
```bash
# unzip the tar archive
mkdir -p ~/cloud-provider-kind-install
tar -xzf cloud-provider-kind*.tar.gz -C ~/cloud-provider-kind-install
# install the binary
sudo install -m 755 ~/cloud-provider-kind-install/cloud-provider-kind /usr/local/bin/cloud-provider-kind
```

### How to get to project files from WSL Ubuntu:

```bash
cd /mnt/c/Users/josep/IdeaProjects/catalog-api/
```

### Adding Secrets:

*Gitlab registry access*
```bash
kubectl create secret docker-registry gitlab-registry \
--docker-server=registry.gitlab.com \
--docker-username=<deploy-token-username> \
--docker-password=<deploy-token>
```

*database secrets from .env*
```bash
kubectl create secret generic catalog-db --from-env-file=.env
```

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
