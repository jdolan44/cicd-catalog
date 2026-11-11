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

For setup of `cloud-provider-kind`, I decided to use port-mapping mode. The mode chosen seems to have no effect on the application behavior, it just changes how exactly the network traffic is routed. In tunnel mode, the ingress is accessed through its assigned IP address. I chose port-mapping mode, since I found it easier to access the ingress through localhost and simply change the port number which Docker assigns to it.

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

Variables used for the HTTPS ingress run:
```bash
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
## P9: Resilience Experiments

### Experiment 1: Self-healing

Terminal command for pod deletion:
```text
kubectl delete pod catalog-api-6b77fddb9f-mrzvt
pod "catalog-api-6b77fddb9f-mrzvt" deleted from default namespace
```

Output from second terminal: a constant loop of HTTP requests. The loop continued to return 200 during and after pod deletion.

```text
josep@JTDmachine:/mnt/c/Users/josep/IdeaProjects/catalog-api$ while true; do
  curl -s -o /dev/null -w '%{http_code}\n' --max-time 2 \
    -H 'Host: catalog.local' \
    "http://localhost:${PORT}/api/v1/products"
  sleep 0.2
done
200
200
200
200
200
200
200
200
...
```

Output of `kubectl get pods -o wide -w`:
```text
NAME                           READY   STATUS    RESTARTS       AGE     IP           NODE              NOMINATED NODE   READINESS GATES
catalog-api-6b77fddb9f-mrzvt   1/1     Running   0              8m18s   10.244.1.3   catalog-worker2   <none>           <none>
catalog-api-6b77fddb9f-wdq4s   1/1     Running   9 (129m ago)   31h     10.244.2.2   catalog-worker    <none>           <none>
db-0                           1/1     Running   7 (130m ago)   2d6h    10.244.2.3   catalog-worker    <none>           <none>
catalog-api-6b77fddb9f-mrzvt   1/1     Terminating   0              8m44s   10.244.1.3   catalog-worker2   <none>           <none>
catalog-api-6b77fddb9f-98lrj   0/1     Pending       0              0s      <none>       <none>            <none>           <none>
catalog-api-6b77fddb9f-98lrj   0/1     Pending       0              0s      <none>       catalog-worker2   <none>           <none>
catalog-api-6b77fddb9f-98lrj   0/1     ContainerCreating   0              0s      <none>       catalog-worker2   <none>           <none>
catalog-api-6b77fddb9f-mrzvt   0/1     Error               0              8m44s   10.244.1.3   catalog-worker2   <none>           <none>
catalog-api-6b77fddb9f-98lrj   0/1     Running             0              1s      10.244.1.4   catalog-worker2   <none>           <none>
catalog-api-6b77fddb9f-mrzvt   0/1     Error               0              8m45s   10.244.1.3   catalog-worker2   <none>           <none>
catalog-api-6b77fddb9f-mrzvt   0/1     Error               0              8m45s   10.244.1.3   catalog-worker2   <none>           <none>
catalog-api-6b77fddb9f-98lrj   1/1     Running             0              23s     10.244.1.4   catalog-worker2   <none>           <none>
```

The above output shows Kubernetes' attempt to create a new api pod after deletion. I was surprised to see that the pod being deleted (`catalog-api-6b77fddb9f-mrzvt`) had a few moments in time where its status was "Error". Perhaps this is because Kubernetes avoids deleting the pod fully until a new pod is created. However, in general, the reports seem to verify that as the pod was being terminated, another one was created in its place.

### Experiment 2: Data Persistence

Experiment terminal output: A new product is added, then the db-0 pod is deleted, then the final GET request is called after the db pod was restored.
```text
josep@JTDmachine:/mnt/c/Users/josep/IdeaProjects/catalog-api$ curl -i -X POST "http://localhost:${PORT}/api/v1/products" \
  -H "Host: catalog.local" \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Test Product",
    "category": "ELECTRONICS",
    "description": "A sample product",
    "unitPrice": 80.00,
    "stockQuantity": 10
  }'
HTTP/1.1 201 Created
vary: Origin,Access-Control-Request-Method,Access-Control-Request-Headers
content-type: application/json
date: Wed, 11 Nov 2026 16:36:59 GMT
x-envoy-upstream-service-time: 485
server: envoy
transfer-encoding: chunked

{"id":7,"name":"Test Product","category":"ELECTRONICS","description":"A sample product","unitPrice":80.00,"stockQuantity":10,"discontinued":false}

josep@JTDmachine:/mnt/c/Users/josep/IdeaProjects/catalog-api$ kubectl delete pod db-0
pod "db-0" deleted from default namespace

josep@JTDmachine:/mnt/c/Users/josep/IdeaProjects/catalog-api$ curl -i "http
://localhost:${PORT}/api/v1/products"   -H "Host: catalog.local"
HTTP/1.1 200 OK
vary: Origin,Access-Control-Request-Method,Access-Control-Request-Headers
content-type: application/json
date: Wed, 11 Nov 2026 16:39:54 GMT
x-envoy-upstream-service-time: 4
server: envoy
transfer-encoding: chunked

[{"id":1,"name":"Test Product","category":"ELECTRONICS","description":"Test description","unitPrice":10.99,"stockQuantity":500,"discontinued":false},{"id":2,"name":"Test Product","category":"ELECTRONICS","description":"Test description","unitPrice":10.99,"stockQuantity":500,"discontinued":false},{"id":3,"name":"Mechanical Keyboard","category":"ELECTRONICS","description":"A mechanical keyboard for testing the Ingress","unitPrice":79.99,"stockQuantity":15,"discontinued":false},{"id":4,"name":"Smoke pen","category":"ELECTRONICS","description":null,"unitPrice":80.00,"stockQuantity":10,"discontinued":false},{"id":5,"name":"Smoke pen","category":"ELECTRONICS","description":null,"unitPrice":80.00,"stockQuantity":10,"discontinued":false},{"id":7,"name":"Test Product","category":"ELECTRONICS","description":"A sample product","unitPrice":80.00,"stockQuantity":10,"discontinued":false}]josep@JTDmachine:/mnt/c/Users/josep/IdeaProjects/catalog-api$
```

Terminal output of `kubectl get pods -o wide -w`, showing the pod restoration:

```text
NAME                           READY   STATUS    RESTARTS       AGE     IP           NODE              NOMINATED NODE   READINESS GATES
catalog-api-6b77fddb9f-98lrj   1/1     Running   3 (21m ago)    11h     10.244.1.2   catalog-worker2   <none>           <none>
catalog-api-6b77fddb9f-wdq4s   1/1     Running   12 (21m ago)   43h     10.244.2.2   catalog-worker    <none>           <none>
db-0                           1/1     Running   8 (22m ago)    2d18h   10.244.2.3   catalog-worker    <none>           <none>
db-0                           1/1     Terminating   8 (22m ago)    2d18h   10.244.2.3   catalog-worker    <none>           <none>
db-0                           0/1     Completed     8 (22m ago)    2d18h   10.244.2.3   catalog-worker    <none>           <none>
db-0                           0/1     Completed     8 (22m ago)    2d18h   10.244.2.3   catalog-worker    <none>           <none>
db-0                           0/1     Completed     8 (22m ago)    2d18h   10.244.2.3   catalog-worker    <none>           <none>
db-0                           0/1     Pending       0              0s      <none>       <none>            <none>           <none>
db-0                           0/1     Pending       0              0s      <none>       catalog-worker    <none>           <none>
db-0                           0/1     ContainerCreating   0              0s      <none>       catalog-worker    <none>           <none>
db-0                           0/1     Running             0              1s      10.244.2.4   catalog-worker    <none>           <none>
db-0                           1/1     Running             0              12s     10.244.2.4   catalog-worker    <none>           <none>
```

After pod deletion, all data was kept intact despite the only existing pod being removed. This is likely due to the presence of a PersistentVolumeClaim, which ensures that data is preserved even when all existing pods go down.

### Experiment 3: Scaling

Experiment terminal output: The first `kubectl apply` scales the application up, and the second `kubectl apply` scales the application down (both by changing `replicas: _` in `k8s/catalog-api.yaml`). After each apply, a GET request verifies that the ingress remains intact.

```text
josep@JTDmachine:/mnt/c/Users/josep/IdeaProjects/catalog-api$ kubectl apply -f k8s/catalog-api.yaml
deployment.apps/catalog-api configured
service/catalog-api unchanged
josep@JTDmachine:/mnt/c/Users/josep/IdeaProjects/catalog-api$ curl -i "http://localhost:${PORT}/api/v1/products/1"   -H "Host: catalog.local"
HTTP/1.1 200 OK
vary: Origin,Access-Control-Request-Method,Access-Control-Request-Headers
content-type: application/json
date: Wed, 11 Nov 2026 17:06:47 GMT
x-envoy-upstream-service-time: 10
server: envoy
transfer-encoding: chunked

{"id":1,"name":"Test Product","category":"ELECTRONICS","description":"Test josep@JTDmachine:/mnt/c/Users/josep/IdeaProjects/catalog-api$ kubectl apply -f k8s/catalog-api.yaml
deployment.apps/catalog-api configured
service/catalog-api unchanged
josep@JTDmachine:/mnt/c/Users/josep/IdeaProjects/catalog-api$ curl -i "http://localhost:${PORT}/api/v1/products/1"   -H "Host: catalog.local"
HTTP/1.1 200 OK
vary: Origin,Access-Control-Request-Method,Access-Control-Request-Headers
content-type: application/json
date: Wed, 11 Nov 2026 17:07:26 GMT
x-envoy-upstream-service-time: 4
server: envoy
transfer-encoding: chunked

{"id":1,"name":"Test Product","category":"ELECTRONICS","description":"Test description","unitPrice":10.99,"stockQuantity":500,"discontinued":false}
```

Terminal output of `kubectl get pods -o wide`: Shows the creation and deletion of the third pod.

```text
NAME                           READY   STATUS    RESTARTS       AGE   IP           NODE              NOMINATED NODE   READINESS GATES
catalog-api-6b77fddb9f-98lrj   1/1     Running   3 (49m ago)    12h   10.244.1.2   catalog-worker2   <none>           <none>
catalog-api-6b77fddb9f-wdq4s   1/1     Running   12 (49m ago)   43h   10.244.2.2   catalog-worker    <none>           <none>
db-0                           1/1     Running   0              27m   10.244.2.4   catalog-worker    <none>           <none>
catalog-api-6b77fddb9f-pmts8   0/1     Pending   0              0s    <none>       <none>            <none>           <none>
catalog-api-6b77fddb9f-pmts8   0/1     Pending   0              0s    <none>       catalog-worker2   <none>           <none>
catalog-api-6b77fddb9f-pmts8   0/1     ContainerCreating   0              0s    <none>       catalog-worker2   <none>           <none>
catalog-api-6b77fddb9f-pmts8   0/1     Running             0              1s    10.244.1.4   catalog-worker2   <none>           <none>
catalog-api-6b77fddb9f-pmts8   1/1     Running             0              33s   10.244.1.4   catalog-worker2   <none>           <none>
catalog-api-6b77fddb9f-pmts8   1/1     Terminating         0              40s   10.244.1.4   catalog-worker2   <none>           <none>
catalog-api-6b77fddb9f-pmts8   0/1     Error               0              41s   10.244.1.4   catalog-worker2   <none>           <none>
catalog-api-6b77fddb9f-pmts8   0/1     Error               0              41s   10.244.1.4   catalog-worker2   <none>           <none>
catalog-api-6b77fddb9f-pmts8   0/1     Error               0              41s   10.244.1.4   catalog-worker2   <none>           <none>
```

The terminal output confirms that scaling changes to the API pod do not have an effect on the ingress. This makes sense in the context of Kubernetes, since the ingress is designed to reliably manage requests to pods, regardless of their creation or deletion.

### Experiment 4: Rollback

To test the rollback feature, I added the following endpoint in ProductController.java. The endpoint `api/v1/products/version` is not present in the original API.

```java
@GetMapping("/version")
public String version() {
    return "Catalog API - Version 2";
}
```

The commit pipeline for this change can be found [here](https://gitlab.com/university-of-scranton/computing-sciences/courses/se-516/students/joseph-dolan/catalog/-/pipelines/3055547437). The commit SHA of the newly created image is 05c1a303, which can be found in the [container registry](https://gitlab.com/university-of-scranton/computing-sciences/courses/se-516/students/joseph-dolan/catalog/container_registry/12871272).

During this experiment, the image SHA was changed to the newer version in `k8s/catalog-api.yaml`. Then, `kubectl apply` makes the change to the deployment. After verifying that the endpoint now exists, the deployment is rolled back. This is followed by a kubectl confirmation that the image has reverted to the previous SHA (`43fcf561`), and another call to the added endpoint to verify it no longer exists (via a 400 response).

```text
josep@JTDmachine:/mnt/c/Users/josep/IdeaProjects/catalog-api$ kubectl apply -f k8s/catalog-api.yaml
deployment.apps/catalog-api configured
service/catalog-api unchanged

josep@JTDmachine:/mnt/c/Users/josep/IdeaProjects/catalog-api$ kubectl get pods
NAME                           READY   STATUS    RESTARTS   AGE
catalog-api-74c576cccf-89hvg   1/1     Running   0          112s
catalog-api-74c576cccf-hhs7v   1/1     Running   0          75s
db-0                           1/1     Running   0          62m

josep@JTDmachine:/mnt/c/Users/josep/IdeaProjects/catalog-api$ curl -i "http://localhost:${PORT}/api/v1/products/version"   -H "Host: catalog.local"
HTTP/1.1 200 OK
vary: Origin,Access-Control-Request-Method,Access-Control-Request-Headers
content-type: text/plain;charset=UTF-8
content-length: 23
date: Wed, 11 Nov 2026 17:40:59 GMT
x-envoy-upstream-service-time: 5
server: envoy

Catalog API - Version 2

josep@JTDmachine:/mnt/c/Users/josep/IdeaProjects/catalog-api$ kubectl rollout status deployment/catalog-api
deployment "catalog-api" successfully rolled out

josep@JTDmachine:/mnt/c/Users/josep/IdeaProjects/catalog-api$ kubectl rollout history deployment/catalog-api
deployment.apps/catalog-api
REVISION  CHANGE-CAUSE
1         <none>
2         <none>
3         <none>
4         <none>

josep@JTDmachine:/mnt/c/Users/josep/IdeaProjects/catalog-api$ kubectl rollout undo deployment/catalog-api
Warning: resource deployments/catalog-api was previously managed with 'kubectl apply'. Rolling back will not update the kubectl.kubernetes.io/last-applied-configuration annotation, which may cause unexpected behavior on future 'kubectl apply' operations. Consider using 'kubectl apply' with your previous configuration file instead.
deployment.apps/catalog-api rolled back

josep@JTDmachine:/mnt/c/Users/josep/IdeaProjects/catalog-api$ kubectl rollout status deployment/catalog-api
Waiting for deployment "catalog-api" rollout to finish: 1 out of 2 new replicas have been updated...
Waiting for deployment "catalog-api" rollout to finish: 1 out of 2 new replicas have been updated...
Waiting for deployment "catalog-api" rollout to finish: 1 out of 2 new replicas have been updated...
Waiting for deployment "catalog-api" rollout to finish: 1 old replicas are pending termination...
Waiting for deployment "catalog-api" rollout to finish: 1 old replicas are pending termination...
deployment "catalog-api" successfully rolled out

josep@JTDmachine:/mnt/c/Users/josep/IdeaProjects/catalog-api$ kubectl get deployment catalog-api \
  -o jsonpath='{.spec.template.spec.containers[*].image}{"\n"}'
registry.gitlab.com/university-of-scranton/computing-sciences/courses/se-516/students/joseph-dolan/catalog:43fcf561

josep@JTDmachine:/mnt/c/Users/josep/IdeaProjects/catalog-api$ curl -i "http://localhost:${PORT}/api/v1/products/version"   -H "Host: catalog.local"
HTTP/1.1 400 Bad Request
vary: Origin,Access-Control-Request-Method,Access-Control-Request-Headers
content-type: application/json
date: Wed, 11 Nov 2026 17:44:40 GMT
x-envoy-upstream-service-time: 68
server: envoy
transfer-encoding: chunked

{"timestamp":"2026-11-11T17:44:40.637+00:00","status":400,"error":"Bad Request","path":"/api/v1/products/version"}
```

Output of `kubectl get pofs -o wide -w`: verifies the creation and deletion of pods during both the `apply` step and the `rollback` step.

```text
NAME                           READY   STATUS    RESTARTS       AGE   IP           NODE              NOMINATED NODE   READINESS GATES
catalog-api-6b77fddb9f-98lrj   1/1     Running   3 (79m ago)    12h   10.244.1.2   catalog-worker2   <none>           <none>
catalog-api-6b77fddb9f-wdq4s   1/1     Running   12 (79m ago)   44h   10.244.2.2   catalog-worker    <none>           <none>
db-0                           1/1     Running   0              57m   10.244.2.4   catalog-worker    <none>           <none>
catalog-api-74c576cccf-89hvg   0/1     Pending   0              0s    <none>       <none>            <none>           <none>
catalog-api-74c576cccf-89hvg   0/1     Pending   0              0s    <none>       catalog-worker2   <none>           <none>
catalog-api-74c576cccf-89hvg   0/1     ContainerCreating   0              0s    <none>       catalog-worker2   <none>           <none>
catalog-api-74c576cccf-89hvg   0/1     Running             0              5s    10.244.1.5   catalog-worker2   <none>           <none>
catalog-api-74c576cccf-89hvg   1/1     Running             0              37s   10.244.1.5   catalog-worker2   <none>           <none>
catalog-api-6b77fddb9f-98lrj   1/1     Terminating         3 (82m ago)    12h   10.244.1.2   catalog-worker2   <none>           <none>
catalog-api-74c576cccf-hhs7v   0/1     Pending             0              0s    <none>       <none>            <none>           <none>
catalog-api-74c576cccf-hhs7v   0/1     Pending             0              0s    <none>       catalog-worker    <none>           <none>
catalog-api-74c576cccf-hhs7v   0/1     ContainerCreating   0              0s    <none>       catalog-worker    <none>           <none>
catalog-api-6b77fddb9f-98lrj   0/1     Error               3 (83m ago)    12h   10.244.1.2   catalog-worker2   <none>           <none>
catalog-api-6b77fddb9f-98lrj   0/1     Error               3 (83m ago)    12h   10.244.1.2   catalog-worker2   <none>           <none>
catalog-api-6b77fddb9f-98lrj   0/1     Error               3 (83m ago)    12h   10.244.1.2   catalog-worker2   <none>           <none>
catalog-api-74c576cccf-hhs7v   0/1     Running             0              6s    10.244.2.5   catalog-worker    <none>           <none>
catalog-api-74c576cccf-hhs7v   1/1     Running             0              37s   10.244.2.5   catalog-worker    <none>           <none>
catalog-api-6b77fddb9f-wdq4s   1/1     Terminating         12 (83m ago)   44h   10.244.2.2   catalog-worker    <none>           <none>
catalog-api-6b77fddb9f-wdq4s   0/1     Error               12 (83m ago)   44h   10.244.2.2   catalog-worker    <none>           <none>
catalog-api-6b77fddb9f-wdq4s   0/1     Error               12 (83m ago)   44h   10.244.2.2   catalog-worker    <none>           <none>
catalog-api-6b77fddb9f-wdq4s   0/1     Error               12 (83m ago)   44h   10.244.2.2   catalog-worker    <none>           <none>
catalog-api-6b77fddb9f-hhzjr   0/1     Pending             0              0s    <none>       <none>            <none>           <none>
catalog-api-6b77fddb9f-hhzjr   0/1     Pending             0              0s    <none>       catalog-worker2   <none>           <none>
catalog-api-6b77fddb9f-hhzjr   0/1     ContainerCreating   0              0s    <none>       catalog-worker2   <none>           <none>
catalog-api-6b77fddb9f-hhzjr   0/1     Running             0              1s    10.244.1.6   catalog-worker2   <none>           <none>
catalog-api-6b77fddb9f-hhzjr   1/1     Running             0              33s   10.244.1.6   catalog-worker2   <none>           <none>
catalog-api-74c576cccf-89hvg   1/1     Terminating         0              4m36s   10.244.1.5   catalog-worker2   <none>           <none>
catalog-api-6b77fddb9f-v5ns5   0/1     Pending             0              0s      <none>       <none>            <none>           <none>
catalog-api-6b77fddb9f-v5ns5   0/1     Pending             0              0s      <none>       catalog-worker    <none>           <none>
catalog-api-6b77fddb9f-v5ns5   0/1     ContainerCreating   0              0s      <none>       catalog-worker    <none>           <none>
catalog-api-74c576cccf-89hvg   0/1     Error               0              4m36s   10.244.1.5   catalog-worker2   <none>           <none>
catalog-api-74c576cccf-89hvg   0/1     Error               0              4m37s   10.244.1.5   catalog-worker2   <none>           <none>
catalog-api-74c576cccf-89hvg   0/1     Error               0              4m37s   10.244.1.5   catalog-worker2   <none>           <none>
catalog-api-6b77fddb9f-v5ns5   0/1     Running             0              1s      10.244.2.6   catalog-worker    <none>           <none>
catalog-api-6b77fddb9f-v5ns5   1/1     Running             0              33s     10.244.2.6   catalog-worker    <none>           <none>
catalog-api-74c576cccf-hhs7v   1/1     Terminating         0              4m32s   10.244.2.5   catalog-worker    <none>           <none>
catalog-api-74c576cccf-hhs7v   0/1     Error               0              4m32s   10.244.2.5   catalog-worker    <none>           <none>
catalog-api-74c576cccf-hhs7v   0/1     Error               0              4m33s   10.244.2.5   catalog-worker    <none>           <none>
catalog-api-74c576cccf-hhs7v   0/1     Error               0              4m33s   10.244.2.5   catalog-worker    <none>           <none>
```

This experiment shows the convenience of the `rollback` feature in kubernetes. Simply using the rollback command allows an `apply` step to be undone quickly and efficiently. I can see this being useful in the event that a bugged and/or dangerous commit makes its way into production, and a reversion to an old version is necessary immediately.

## P9: Final Report

1. Your Deployment has metadata.labels, spec.selector.matchLabels and
   spec.template.metadata.labels, and your Service has a selector. What does each one do,
   and why does the Service selector leave out version?
   - `metadata.labels` creates labels used to identify the API deployment object itself. `spec.selector.matchLabels` is used by the Deployment object to figure out which pods belong to that deployment. `spec.template.metadata.labels` defines the label for each pod in the deployment, and allows them to be discovered by the Deployment and Service. The service selector helps to identify which pods can be accessed by the Service object. This selector does not include a version because Kubernetes allows for pods of different versions to be run simultaneously. For example, if a developer wants to slowly roll out a feature by creating a single new pod with a newer version, all pods can be identified by the service regardless of their version ID.
2. Why is PostgreSQL a StatefulSet with volumeClaimTemplates while the API is a
   Deployment? What would go wrong if the database were a Deployment with 2 replicas?
   - PostgreSQL is "Stateful" because databases inherently need to represent a consistent state, so it must be represented with a StatefulSet with volumeClaimTemplates. In contrast, the API is "Stateless", and therefore better suited as a deployment. The stateless APIs can be created and destroyed at any time because they do not contain any intrinsic data that may be lost. On the other hand, the database pods need a way to persist data after their deletion. If the database were a deployment with two replicas, each pod may have its own state that is completely deleted upon the pod's destruction. Another possible issue is that recreation of a database pod may overwrite existing data in the database, causing it to be lost.
3. Follow one HTTPS request from your curl to a catalog API pod: name each component it
   passes through (Ingress controller, Service, pod), and say where the encryption ends.
   - An HTTPS request is first sent to the ingress controller, then to a service, then to a ready pod controlled by the service. Once the request is handled, it is routed backwards to the client which made the request. HTTPS encryption ends when it is received by the Ingress controller. From there, it is routed using standard HTTP through the other components in the cluster.
4. What is the difference between your readiness probe and your liveness probe? Describe
   what happens to traffic through the Ingress if the readiness path is wrong.
   - A liveness probe determines if the pod is healthy. In the case of catalog-api, it simply checks if port 8080 can be accessed. In contrast, a readiness probe checks if the pod is ready to handle requests. In the catalog-api, this check is done via a GET request of all products. If the readiness path is incorrect for a pod, it is not given any traffic from the ingress. Even if the pod is capable of handling traffic, a failed readiness probe notifies the ingress that it should not send traffic to the pod.  
5. Kubernetes Secrets are base64-encoded, not encrypted. Who can read your catalog-db
   and catalog-tls Secrets, and why must neither be committed to Git?
   - The secrets can be accessed by anyone who can read the files which the secrets were created from (namely, `.env` and `catalog.crt`). They can also be accessed by anyone with access to the kubernetes cluster. Base64 encoding is different from encryption because encodings can be very easily decoded to obtain the original data. No secret files should be commited to Git since they can always be accessed by a commit SHA, even if the secret files are removed in a later commit.
6. Describe one thing that broke while you did this assignment, the commands you used to
   find the cause (describe, logs, events, ...) and the fix.
   - A common problem I faced during the assignment was having an incorrect port set for curl commands. Since I used port-forwarding, I did not realize that each new run of cloud-provider-kind uses a new port. I identified the problem using `docker ps`, and found that the port had changed. Similarly, I tried to use the same port after setting up HTTPS, and quickly realized that two separate ports were used for HTTP and HTTPS.
7. Use of AI. Which tools did you use, for which parts, and one place where you had to
   correct or reject what the AI suggested.
   - I used ChatGPT during the following parts. It was mostly used to generate documents which were then verified by me.
     - P1: to generate a baseline kind-cluster.yaml file.
     - P2: to assist in the creation of new pipeline stages, as well as hidden stages so that not every commit would cause a new pipeline.
     - P4: to generate a baseline postgres.yaml.
     - P5: to generate a baseline catalog-api.yaml.
     - P6: to generate a baseline catalog-ingress.yaml, and to troubleshoot the ingress (see further notes below).
     - P7: error checking in the formatting of my first HTTPS request.
     - P8: To generate curl commands for each smoke test case, and to format the required table.
     - P9: To generate commands used in each smoke test (which were then tested by-hand).
   - The part I had to correct AI on the most during my usage was during a troubleshooting phase when I set up my ingress. I used it to dialogue through what might be the issue, and eventually I gave AI full permissions to fix the issue itself. It understood the issue (automatic port assignment by docker was broken), but unfortunately, it provided a strange workaround which I didn't find to be appropriate. In the end, I discovered that the problem was due to my outdated version of Docker Desktop, so a simple update solved the issue.