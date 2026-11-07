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