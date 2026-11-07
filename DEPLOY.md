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