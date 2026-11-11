# Assignment 5 Report: Deployment with K8s

## P1: The Cluster

Output of `kubectl get nodes -o wide`:
```text
NAME                    STATUS   ROLES           AGE     VERSION   INTERNAL-IP   EXTERNAL-IP   OS-IMAGE                         KERNEL-VERSION                      CONTAINER-RUNTIME
catalog-control-plane   Ready    control-plane   2m34s   v1.33.4   172.18.0.3    <none>        Debian GNU/Linux 12 (bookworm)   6.18.54.1-microsoft-standard-WSL2   containerd://2.1.3
catalog-worker          Ready    <none>          2m23s   v1.33.4   172.18.0.2    <none>        Debian GNU/Linux 12 (bookworm)   6.18.54.1-microsoft-standard-WSL2   containerd://2.1.3
catalog-worker2         Ready    <none>          2m23s   v1.33.4   172.18.0.4    <none>        Debian GNU/Linux 12 (bookworm)   6.18.54.1-microsoft-standard-WSL2   containerd://2.1.3
```

## P2: The API image

[Link to the passing pipeline](https://gitlab.com/university-of-scranton/computing-sciences/courses/se-516/students/joseph-dolan/catalog/-/pipelines/3039386568)

Below is a screenshot of the two image tags published during the successful pipeline. During each docker-image stage, the image is built and then published with two tags, `latest` and its commit SHA (in later commits, this is changed to a shortened SHA).
![img.png](images/docker_image_tags.png)

## P3: Database Secrets

Output from `kubectl get secrets`:
```text
NAME              TYPE                             DATA   AGE
catalog-db        Opaque                           3      3m29s
gitlab-registry   kubernetes.io/dockerconfigjson   1      16m
```

Output from `kubectl describe secret catalog-db`:
```text
Name:         catalog-db
Namespace:    default
Labels:       <none>
Annotations:  <none>

Type:  Opaque

Data
====
POSTGRES_DB:        9 bytes
POSTGRES_PASSWORD:  43 bytes
POSTGRES_USER:      13 bytes
```

## P4: PostgreSQL as a StatefulSet

Output from `kubectl get statefulset,pod,pvc,svc -l app=db -o wide`:
```text
kubectl get statefulset,pod,pvc,svc -l app=db -o wide
NAME       READY   STATUS    RESTARTS   AGE     IP           NODE             NOMINATED NODE   READINESS GATES
pod/db-0   1/1     Running   0          7m25s   10.244.2.3   catalog-worker   <none>           <none>

NAME                                       STATUS   VOLUME                                     CAPACITY   ACCESS MODES   STORAGECLASS   VOLUMEATTRIBUTESCLASS   AGE     VOLUMEMODE
persistentvolumeclaim/postgres-data-db-0   Bound    pvc-9329141a-84e7-40f7-8f25-aafc28631f62   1Gi        RWO            standard       <unset>                 7m25s   Filesystem
```

## P5: Product API Deployment and Service

Output from `kubectl get deploy,rs,pods -l app=catalog-api -o wide`:

```text
NAME                          READY   UP-TO-DATE   AVAILABLE   AGE   CONTAINERS    IMAGES                                                                                                                SELECTOR
deployment.apps/catalog-api   2/2     2            2           29m   catalog-api   registry.gitlab.com/university-of-scranton/computing-sciences/courses/se-516/students/joseph-dolan/catalog:43fcf561   app=catalog-api,tier=backend

NAME                                     DESIRED   CURRENT   READY   AGE   CONTAINERS    IMAGES                                                                                                                SELECTOR
replicaset.apps/catalog-api-5fc459df79   0         0         0       13m   catalog-api   registry.gitlab.com/university-of-scranton/computing-sciences/courses/se-516/students/joseph-dolan/catalog:43fcf561   app=catalog-api,pod-template-hash=5fc459df79,tier=backend
replicaset.apps/catalog-api-6784844f99   0         0         0       29m   catalog-api   registry.gitlab.com/university-of-scranton/computing-sciences/courses/se-516/students/joseph-dolan/catalog:43fcf561   app=catalog-api,pod-template-hash=6784844f99,tier=backend
replicaset.apps/catalog-api-6b77fddb9f   2         2         2       12m   catalog-api   registry.gitlab.com/university-of-scranton/computing-sciences/courses/se-516/students/joseph-dolan/catalog:43fcf561   app=catalog-api,pod-template-hash=6b77fddb9f,tier=backend

NAME                               READY   STATUS    RESTARTS   AGE   IP           NODE              NOMINATED NODE   READINESS GATES
pod/catalog-api-6b77fddb9f-6vrjj   1/1     Running   0          10m   10.244.2.7   catalog-worker    <none>           <none>
pod/catalog-api-6b77fddb9f-7qgq9   1/1     Running   0          12m   10.244.1.4   catalog-worker2   <none>           <none>
```

Output from `kubectl get endpointslices -l kubernetes.io/service-name=catalog-api`:

```text
NAME                ADDRESSTYPE   PORTS   ENDPOINTS               AGE
catalog-api-5kjfd   IPv4          8080    10.244.1.4,10.244.2.7   33m
```

The deployment selector uses the labels `app: catalog-api` and `tier: backend` in order to identify which pods it manages. The pod template uses the same two labels as its deployment selector so that they can be identified by the deployment. Each pod also has a `version: <sha>` label to identify the current version of a pod. The service selecter also uses the same `app` and `tier` labels. If the service selector labels do not match, the service will not be able to discover its pods as endpoints. If the deployment selector has improper labels, kubernetes will reject the deployment as invalid.

## P6: Ingress Setup

For setup of `cloud-provider-kind`, I decided to use port-mapping mode. The mode chosen seems to have no effect on the application behavior, it just changes how exactly the network traffic is routed. In tunnel mode, the ingress is accessed through its assigned IP address. I chose port-mapping mode, since i found it easier to access the ingress through localhost and simply change the port number which Docker assigns to it.

Output from `kubectl get ingressclass`:

```text
NAME                  CONTROLLER                            PARAMETERS   AGE
cloud-provider-kind   kind.sigs.k8s.io/ingress-controller   <none>       18h
```

The ingress manifest can be found at [k8s/catalog-ingress.yaml](k8s/catalog-ingress.yaml).

Output from `kubectl get ingress catalog-ingress`:

```text
NAME              CLASS                 HOSTS           ADDRESS                            PORTS   AGE
catalog-ingress   cloud-provider-kind   catalog.local   172.18.0.2,fc00:f853:ccd:e793::2   80      18h
```

Output from `kubectl describe ingress catalog-ingress`:
```text
Name:             catalog-ingress
Labels:           app=catalog-api
Namespace:        default
Address:          172.18.0.2,fc00:f853:ccd:e793::2
Ingress Class:    cloud-provider-kind
Default backend:  <default>
Rules:
  Host           Path  Backends
  ----           ----  --------
  catalog.local
                 /api/v1/products   catalog-api:80 (10.244.1.2:8080,10.244.2.4:8080)
Annotations:     <none>
Events:          <none>
```

Below are the requested `curl` commands and their output. For each command, the variable PORT should be set to the docker-assigned port of the ingress. Prior to running each command, two test items were added to the application.

### 1. GET: All Products
Command:
```bash
curl -i \
  -H 'Host: catalog.local' \
  http://localhost:$PORT/api/v1/products
```
Output:
```text
HTTP/1.1 200 OK
vary: Origin,Access-Control-Request-Method,Access-Control-Request-Headers
content-type: application/json
date: Mon, 09 Nov 2026 21:44:10 GMT
x-envoy-upstream-service-time: 4
server: envoy
transfer-encoding: chunked

[{"id":1,"name":"Test Product","category":"ELECTRONICS","description":"Test description","unitPrice":10.99,"stockQuantity":500,"discontinued":false},{"id":2,"name":"Test Product","category":"ELECTRONICS","description":"Test description","unitPrice":10.99,"stockQuantity":500,"discontinued":false}]
```

### 2. POST: Create Product
Command:
```bash
curl -i -X POST \
  -H 'Host: catalog.local' \
  -H 'Content-Type: application/json' \
  -d '{
    "name": "Mechanical Keyboard",
    "category": "ELECTRONICS",
    "description": "A mechanical keyboard for testing the Ingress",
    "unitPrice": 79.99,
    "stockQuantity": 15,
    "discontinued": false
  }' \
  http://localhost:$PORT/api/v1/products
```
Output:
```text
HTTP/1.1 201 Created
vary: Origin,Access-Control-Request-Method,Access-Control-Request-Headers
content-type: application/json
date: Mon, 09 Nov 2026 21:47:53 GMT
x-envoy-upstream-service-time: 1000
server: envoy
transfer-encoding: chunked

{"id":3,"name":"Mechanical Keyboard","category":"ELECTRONICS","description":"A mechanical keyboard for testing the Ingress","unitPrice":79.99,"stockQuantity":15,"discontinued":false}
```

### 3. GET: Ingress-generated 404
Command:
```bash
curl -i \
  -H 'Host: catalog.local' \
  http://localhost:$PORT/actuator/health
```
Output:
```text
HTTP/1.1 404 Not Found
date: Mon, 09 Nov 2026 21:49:06 GMT
server: envoy
content-length: 0
```

### 4. GET: Application-generated 404
Command:
```bash
curl -i \
  -H 'Host: catalog.local' \
  http://localhost:$PORT/api/v1/products/999999
```
Output:
```text
HTTP/1.1 404 Not Found
vary: Origin,Access-Control-Request-Method,Access-Control-Request-Headers
content-type: application/json
date: Mon, 09 Nov 2026 21:56:36 GMT
x-envoy-upstream-service-time: 185
server: envoy
transfer-encoding: chunked

{"error":"Product with ID 999999 not found"}
```

### 5. Get: Without Required Header
Command:
```text
curl -i \
  http://localhost:$PORT/api/v1/products
```
Output:
```text
HTTP/1.1 404 Not Found
date: Mon, 09 Nov 2026 21:57:21 GMT
server: envoy
content-length: 0
```

## P7: HTTPS at the Ingress

### 1-2: Certificate and TLS Secret
Terminal output for each command requested in steps 1-2:
```text
josep@JTDmachine:~$ openssl req -x509 -newkey rsa:2048 -nodes -days 90 \
-keyout catalog.key -out catalog.crt \
-subj "/CN=catalog.local" -addext "subjectAltName=DNS:catalog.local"
openssl x509 -in catalog.crt -noout -subject -ext subjectAltName -enddate
......+.+.....+.+...+............+.........+...+..+...+......+.+.....+......+.......+.....+...+....+.........+..+++++++++++++++++++++++++++++++++++++++*...........+..........+..+...+....+.........+..............+.+......+...+...+..+......+.+.....+......+...+.........+.+.........+.....+...+....+......+.....+...+.+.....+.+..............+.+...+.....+.......+........+.+......+.....+.......+++++++++++++++++++++++++++++++++++++++*.......+......+........+.+.....+.......+.....+..................+.........+..........+.....+...+...............+.........+.+...+..............+...+.........+...+............+.............+........+....+...+......+...............+......+...+...+........+.......+..+.............+...............+.....+.........+.+..+................+..+...+.+......+..+.+..+...+....+...+.........+........+......+.........+...+.........+....+..............+.+...............+.........+.....+...+.........+...+.......+.....+...+.+.....+.........+...+...............+.......+............+........+...+...+....+...+...+..+.......+............+........+.+..+...................+....................+.+..+...+.......+..+.........+....+.....+.+.....+..........+.....+.+...........+..........+..+.......+.........+..+...+.......+.....+....+.....+...+.............+...+.....+....+.....+.......+.....+.+.........+...+........+.......+......+..+...+....+..+....+..+............+...+...+.+......+........+......+.+..+......................+......+...............+............+..+...+...+.........+...+...+..........+..+.+......+.....+.........+......+...+.+..+...+............+..........+...+.....+......+.+..+.+.........+.......................+..........+...+.....+.......+..+.+............+..+...+.......+...............++++++
............+...+++++++++++++++++++++++++++++++++++++++*.+..+....+...+.....+.......+.....+++++++++++++++++++++++++++++++++++++++*..+....+.....+......+.......+...+.....+...+......+.+..+.....................+.........+.......+...+..+.+..............+....+..+..........++++++
-----
subject=CN=catalog.local
X509v3 Subject Alternative Name:
    DNS:catalog.local
notAfter=Feb  8 02:37:24 2027 GMT

josep@JTDmachine:~$ kubectl create secret tls catalog-tls --cert=catalog.crt --key=catalog.key

secret/catalog-tls created

josep@JTDmachine:~$ rm catalog.key

josep@JTDmachine:~$ kubectl describe secret catalog-tls

Name:         catalog-tls
Namespace:    default
Labels:       <none>
Annotations:  <none>

Type:  kubernetes.io/tls

Data
====
tls.crt:  1159 bytes
tls.key:  1704 bytes


```

### 3. TLS section added to Ingress
Below shows the added TLS section of the ingress:
```yaml
  tls:
    - hosts:
        - catalog.local
      secretName: catalog-tls

  rules:
```

Result of `kubectl apply -f k8s/catalog-ingress.yaml` verifies that port 443 is in use for HTTPS.
```text
NAME              CLASS                 HOSTS           ADDRESS                            PORTS     AGE
catalog-ingress   cloud-provider-kind   catalog.local   172.18.0.5,fc00:f853:ccd:e793::5   80, 443   25h
```

Command to connect via HTTPS:

```bash
curl -sS --cacert catalog.crt --resolve "catalog.local:${PORT}:127.0.0.1" https://catalog.local:${PORT}/api/v1/products
```

### 4. HTTPS request which verifies certificate:

```text
curl -sS --cacert catalog.crt --resolve "catalog.local:${PORT}:127.0.0.1" https://catalog.local:${PORT}/api/v1/products

[{"id":1,"name":"Test Product","category":"ELECTRONICS","description":"Test description","unitPrice":10.99,"stockQuantity":500,"discontinued":false},{"id":2,"name":"Test Product","category":"ELECTRONICS","description":"Test description","unitPrice":10.99,"stockQuantity":500,"discontinued":false},{"id":3,"name":"Mechanical Keyboard","category":"ELECTRONICS","description":"A mechanical keyboard for testing the Ingress","unitPrice":79.99,"stockQuantity":15,"discontinued":false}]
```

### 5. TLS Troubleshooting
During TLS setup, I ran into a few issues but was able to successfully troubleshoot them. First, I made changes to my ingress manifest but forgot to apply the changes using `kubectl apply`. I diagnosed this via the `kubectl get ingress` command, which showed that my ingress was not using port 443. After reapplying the manifest, I also forgot to switch the port number, since they are automatically reassigned after each apply. This is also when I realized that two separate ports are used to forward to 80 and 443 respectively.

## P8: Smoke Test

Variables used for the HTTPS ingress run
```bash
PORT=62313
BASE=https://catalog.local:${PORT}
OPTS=(--cacert catalog.crt --resolve "catalog.local:${PORT}:127.0.0.1" --max-time 15)
```

Run on November 10, 2026, against the Kubernetes ingress over HTTPS. S1 returned product ID `6`, so the remaining product-specific commands used `ID=6`. S9 used `-1` as the missing ID.

| Case | Exact command run | Expected status | Actual status | Result |
| --- | --- | --- | --- | --- |
| S1 | `curl -sS "${OPTS[@]}" -i -X POST "$BASE/api/v1/products" -H 'Content-Type: application/json' -d '{"name":"Smoke pen","unitPrice":80.00,"stockQuantity":10,"category":"ELECTRONICS"}'` | 201 | 201 | PASS |
| S2 | `curl -sS "${OPTS[@]}" -i "$BASE/api/v1/products/$ID"` | 200, same values | 200, same values | PASS |
| S3 | `curl -sS "${OPTS[@]}" -i "$BASE/api/v1/products"` | 200 | 200 | PASS |
| S4 | `curl -sS "${OPTS[@]}" -i -X PUT "$BASE/api/v1/products/$ID" -H 'Content-Type: application/json' -d '{"name":"Smoke pen","unitPrice":40,"stockQuantity":10,"category":"ELECTRONICS","discontinued":false}'` | 200 | 200 | PASS |
| S5 | `curl -sS "${OPTS[@]}" -i -X PUT "$BASE/api/v1/products/$ID" -H 'Content-Type: application/json' -d '{"name":"Smoke pen","unitPrice":19.99,"stockQuantity":10,"category":"ELECTRONICS","discontinued":false}'` | 400 | 400 | PASS |
| S6 | `curl -sS "${OPTS[@]}" -i -X PUT "$BASE/api/v1/products/$ID" -H 'Content-Type: application/json' -d '{"name":"Smoke pen","unitPrice":40,"stockQuantity":11,"category":"ELECTRONICS","discontinued":true}'` | 400 | 400 | PASS |
| S7 | `curl -sS "${OPTS[@]}" -i -X PUT "$BASE/api/v1/products/$ID" -H 'Content-Type: application/json' -d '{"name":"Smoke pen","unitPrice":41,"stockQuantity":10,"category":"ELECTRONICS","discontinued":true}'` | 400 | 400 | PASS |
| S8 | `curl -sS "${OPTS[@]}" -i -X PUT "$BASE/api/v1/products/$ID" -H 'Content-Type: application/json' -d '{"name":"Smoke pen","unitPrice":40,"stockQuantity":9,"category":"ELECTRONICS","discontinued":true}'` | 200 | 200 | PASS |
| S9 | `curl -sS "${OPTS[@]}" -i "$BASE/api/v1/products/-1"` | 404 | 404 | PASS |
| S10 | `curl -sS "${OPTS[@]}" -i -X DELETE "$BASE/api/v1/products/$ID"`<br>`curl -sS "${OPTS[@]}" -i "$BASE/api/v1/products/$ID"` | 204 (or 200), then 404 | 204, then 404 | PASS |

Between S5 and S6, this setup request marked the product discontinued while keeping the price at 40 and the stock at 10. It returned `200 OK`.

```bash
curl -sS "${OPTS[@]}" -i -X PUT "$BASE/api/v1/products/$ID" -H 'Content-Type: application/json' -d '{"name":"Smoke pen","unitPrice":40,"stockQuantity":10,"category":"ELECTRONICS","discontinued":true}'
```

### Console results

HTTP status lines and response bodies from the run are shown below.

```text
=== S1 ===
HTTP/1.1 201 Created
{"id":6,"name":"Smoke pen","category":"ELECTRONICS","description":null,"unitPrice":80.00,"stockQuantity":10,"discontinued":false}

=== S2 ===
HTTP/1.1 200 OK
{"id":6,"name":"Smoke pen","category":"ELECTRONICS","description":null,"unitPrice":80.00,"stockQuantity":10,"discontinued":false}

=== S3 ===
HTTP/1.1 200 OK
[{"id":1,"name":"Test Product","category":"ELECTRONICS","description":"Test description","unitPrice":10.99,"stockQuantity":500,"discontinued":false},{"id":2,"name":"Test Product","category":"ELECTRONICS","description":"Test description","unitPrice":10.99,"stockQuantity":500,"discontinued":false},{"id":3,"name":"Mechanical Keyboard","category":"ELECTRONICS","description":"A mechanical keyboard for testing the Ingress","unitPrice":79.99,"stockQuantity":15,"discontinued":false},{"id":4,"name":"Smoke pen","category":"ELECTRONICS","description":null,"unitPrice":80.00,"stockQuantity":10,"discontinued":false},{"id":5,"name":"Smoke pen","category":"ELECTRONICS","description":null,"unitPrice":80.00,"stockQuantity":10,"discontinued":false},{"id":6,"name":"Smoke pen","category":"ELECTRONICS","description":null,"unitPrice":80.00,"stockQuantity":10,"discontinued":false}]

=== S4 ===
HTTP/1.1 200 OK
{"id":6,"name":"Smoke pen","category":"ELECTRONICS","description":null,"unitPrice":40,"stockQuantity":10,"discontinued":false}

=== S5 ===
HTTP/1.1 400 Bad Request
{"error":"Product price cannot be decreased by more than 50% in one update"}

=== Setup for S6–S8 ===
HTTP/1.1 200 OK
{"id":6,"name":"Smoke pen","category":"ELECTRONICS","description":null,"unitPrice":40,"stockQuantity":10,"discontinued":true}

=== S6 ===
HTTP/1.1 400 Bad Request
{"error":"The stock quantity of a discontinued product cannot be increased"}

=== S7 ===
HTTP/1.1 400 Bad Request
{"error":"The price of a discontinued product cannot be modified"}

=== S8 ===
HTTP/1.1 200 OK
{"id":6,"name":"Smoke pen","category":"ELECTRONICS","description":null,"unitPrice":40,"stockQuantity":9,"discontinued":true}

=== S9 ===
HTTP/1.1 404 Not Found
{"error":"Product with ID -1 not found"}

=== S10 DELETE ===
HTTP/1.1 204 No Content

=== S10 GET ===
HTTP/1.1 404 Not Found
{"error":"Product with ID 6 not found"}

```
