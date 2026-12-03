

# How to Deploy the Monitoring Tech Stack in Kubernetes Through Helm
> <img width="2336" height="1752" alt="a581aa5e-7d30-4dfc-abb4-e6648a4603b1" src="https://github.com/user-attachments/assets/935b09ce-df5e-40fe-90a6-a58201b69fd7" />




This guide covers the complete end-to-end setup for deploying **Prometheus, Grafana, Loki, Exporters, and Grafana Alloy (Log Collector)** in a single automated Helm release, with Grafana exposed directly via **NodePort** (no `kubectl port-forward` required).

---

## 1. Prerequisites

* A running Kubernetes cluster (`kubectl` configured with cluster admin access)
* **Helm v3** installed on your control plane or local machine

---

## 2. Deploy the Complete Stack (With Grafana NodePort Enabled)

Run the commands below to add the Helm repository and deploy the entire stack into the `monitoring` namespace. This configuration automatically mounts a writable volume at `/var/loki` (preventing read-only filesystem startup errors) and exposes Grafana on **NodePort `30080**`.

```bash
# 1. Add and update the Helm repository
helm repo add rishang https://rishang.github.io/helm-charts/charts
helm repo update

# 2. Install the complete monitoring stack with Grafana NodePort
helm upgrade --install monitoring rishang/loki-stack \
  --namespace monitoring \
  --create-namespace \
  --set-json 'loki.singleBinary.extraVolumes=[{"name":"var-loki","emptyDir":{}}]' \
  --set-json 'loki.singleBinary.extraVolumeMounts=[{"name":"var-loki","mountPath":"/var/loki"}]' \
  --set kube-prometheus-stack.grafana.service.type=NodePort \
  --set kube-prometheus-stack.grafana.service.nodePort=30080

```

**Verify the Deployment:**
Wait 60–90 seconds for all containers to start, then check the pods:

```bash
kubectl get pods -n monitoring

```

Ensure all pods (including `monitoring-loki-0`, `monitoring-grafana`, `monitoring-alloy`, and `prometheus-monitoring-...`) show **`Running`** status.

---

## 3. Retrieve Grafana Credentials & Access the Dashboard

1. **Get the Grafana `admin` password:**
```bash
kubectl get secret -n monitoring monitoring-grafana -o jsonpath="{.data.admin-password}" | base64 --decode ; echo

```


2. **Find your Kubernetes Node IP:**
```bash
kubectl get nodes -o wide

```


*(Copy the `INTERNAL-IP` or `EXTERNAL-IP` of any node in your cluster.)*
3. **Log in to Grafana:**
* **URL:** `http://<YOUR-NODE-IP>:30080`
* **Username:** `admin`
* **Password:** *(the decoded string printed in Step 1)*


4. **Verify Metrics & Logs in the UI:**
* **Metrics:** Navigate to **Dashboards** → **Kubernetes / Compute Resources / Cluster**.
* **Logs:** Navigate to **Explore** (compass icon) → select **Loki** at the top-left → run `{namespace="monitoring"}`.



---

## 4. Troubleshooting: Manually Open or Fix the Grafana NodePort

If the stack was already installed without NodePort or if `monitoring-grafana` is still showing as `ClusterIP`, patch the service directly to open NodePort `30080`:

```bash
kubectl patch svc monitoring-grafana -n monitoring \
  -p '{"spec": {"type": "NodePort", "ports": [{"port": 80, "targetPort": "service", "nodePort": 30080}]}}'

```

**Verify the Service:**

```bash
kubectl get svc monitoring-grafana -n monitoring

```

Confirm that `TYPE` is **`NodePort`** and `PORT(S)` displays **`80:30080/TCP`**.

*(Note: If the page still does not load in your browser, verify that your cloud security group or host firewall allows inbound TCP traffic on port `30080`.)*

---

## 5. Uninstall the Complete Monitoring Stack

To cleanly remove all monitoring components, services, and the namespace from your cluster:

```bash
# 1. Uninstall the Helm release
helm uninstall monitoring -n monitoring

# 2. Delete the monitoring namespace and any remaining resources
kubectl delete namespace monitoring

```

**Verify Cleanup:**

```bash
kubectl get all -n monitoring

```

Confirm that the output returns `No resources found` or `Error from server (NotFound): namespaces "monitoring" not found`.



```bash
root@controlplane:~$ kubectl get all -n monitoring 
NAME                                                         READY   STATUS    RESTARTS   AGE
pod/alertmanager-monitoring-kube-prometheus-alertmanager-0   2/2     Running   0          5m9s
pod/monitoring-alloy-5rwvb                                   2/2     Running   0          5m32s
pod/monitoring-alloy-8jw4j                                   2/2     Running   0          5m32s
pod/monitoring-grafana-7696d45cc5-2l5xb                      3/3     Running   0          5m32s
pod/monitoring-kube-prometheus-operator-7f9ff754f4-7ws4h     1/1     Running   0          5m32s
pod/monitoring-kube-state-metrics-589df787f8-l4zbj           1/1     Running   0          5m32s
pod/monitoring-loki-0                                        2/2     Running   0          5m31s
pod/monitoring-loki-results-cache-0                          2/2     Running   0          5m31s
pod/monitoring-prometheus-node-exporter-bxw4g                1/1     Running   0          5m32s
pod/monitoring-prometheus-node-exporter-g2s56                1/1     Running   0          5m32s
pod/prometheus-monitoring-kube-prometheus-prometheus-0       2/2     Running   0          5m8s

NAME                                              TYPE        CLUSTER-IP       EXTERNAL-IP   PORT(S)                      AGE
service/alertmanager-operated                     ClusterIP   None             <none>        9093/TCP,9094/TCP,9094/UDP   5m10s
service/loki-headless                             ClusterIP   None             <none>        3100/TCP                     5m33s
service/monitoring-alloy                          ClusterIP   10.96.241.83     <none>        12345/TCP                    5m33s
service/monitoring-grafana                        NodePort    10.100.121.139   <none>        80:30080/TCP                 5m33s
service/monitoring-kube-prometheus-alertmanager   ClusterIP   10.105.102.34    <none>        9093/TCP,8080/TCP            5m33s
service/monitoring-kube-prometheus-operator       ClusterIP   10.108.114.17    <none>        443/TCP                      5m33s
service/monitoring-kube-prometheus-prometheus     ClusterIP   10.110.15.77     <none>        9090/TCP,8080/TCP            5m33s
service/monitoring-kube-state-metrics             ClusterIP   10.101.88.142    <none>        8080/TCP                     5m33s
service/monitoring-loki                           ClusterIP   10.102.29.187    <none>        3100/TCP,9095/TCP            5m33s
service/monitoring-loki-memberlist                ClusterIP   None             <none>        7946/TCP                     5m33s
service/monitoring-loki-results-cache             ClusterIP   None             <none>        11211/TCP,9150/TCP           5m33s
root@controlplane:~$ kubectl get all -n monitoring 
NAME                                                         READY   STATUS    RESTARTS   AGE
pod/alertmanager-monitoring-kube-prometheus-alertmanager-0   2/2     Running   0          11m
pod/monitoring-alloy-5rwvb                                   2/2     Running   0          11m
pod/monitoring-alloy-8jw4j                                   2/2     Running   0          11m
pod/monitoring-grafana-7696d45cc5-2l5xb                      3/3     Running   0          11m
pod/monitoring-kube-prometheus-operator-7f9ff754f4-7ws4h     1/1     Running   0          11m
pod/monitoring-kube-state-metrics-589df787f8-l4zbj           1/1     Running   0          11m
pod/monitoring-loki-0                                        2/2     Running   0          11m
pod/monitoring-loki-results-cache-0                          2/2     Running   0          11m
pod/monitoring-prometheus-node-exporter-bxw4g                1/1     Running   0          11m
pod/monitoring-prometheus-node-exporter-g2s56                1/1     Running   0          11m
pod/prometheus-monitoring-kube-prometheus-prometheus-0       2/2     Running   0          11m

NAME                                              TYPE        CLUSTER-IP       EXTERNAL-IP   PORT(S)                      AGE
service/alertmanager-operated                     ClusterIP   None             <none>        9093/TCP,9094/TCP,9094/UDP   11m
service/loki-headless                             ClusterIP   None             <none>        3100/TCP                     11m
service/monitoring-alloy                          ClusterIP   10.96.241.83     <none>        12345/TCP                    11m
service/monitoring-grafana                        NodePort    10.100.121.139   <none>        80:30080/TCP                 11m
service/monitoring-kube-prometheus-alertmanager   ClusterIP   10.105.102.34    <none>        9093/TCP,8080/TCP            11m
service/monitoring-kube-prometheus-operator       ClusterIP   10.108.114.17    <none>        443/TCP                      11m
service/monitoring-kube-prometheus-prometheus     ClusterIP   10.110.15.77     <none>        9090/TCP,8080/TCP            11m
service/monitoring-kube-state-metrics             ClusterIP   10.101.88.142    <none>        8080/TCP                     11m
service/monitoring-loki                           ClusterIP   10.102.29.187    <none>        3100/TCP,9095/TCP            11m
service/monitoring-loki-memberlist                ClusterIP   None             <none>        7946/TCP                     11m
service/monitoring-loki-results-cache             ClusterIP   None             <none>        11211/TCP,9150/TCP           11m
service/monitoring-prometheus-node-exporter       ClusterIP   10.96.47.149     <none>        9100/TCP                     11m
service/prometheus-operated                       ClusterIP   None             <none>        9090/TCP                     11m

NAME                                                 DESIRED   CURRENT   READY   UP-TO-DATE   AVAILABLE   NODE SELECTOR            AGE
daemonset.apps/monitoring-alloy                      2         2         2       2            2           <none>                   11m
daemonset.apps/monitoring-prometheus-node-exporter   2         2         2       2            2           kubernetes.io/os=linux   11m

NAME                                                  READY   UP-TO-DATE   AVAILABLE   AGE
deployment.apps/monitoring-grafana                    1/1     1            1           11m
deployment.apps/monitoring-kube-prometheus-operator   1/1     1            1           11m
deployment.apps/monitoring-kube-state-metrics         1/1     1            1           11m

NAME                                                             DESIRED   CURRENT   READY   AGE
replicaset.apps/monitoring-grafana-7696d45cc5                    1         1         1       11m
replicaset.apps/monitoring-kube-prometheus-operator-7f9ff754f4   1         1         1       11m
replicaset.apps/monitoring-kube-state-metrics-589df787f8         1         1         1       11m

NAME                                                                    READY   AGE
statefulset.apps/alertmanager-monitoring-kube-prometheus-alertmanager   1/1     11m
statefulset.apps/monitoring-loki                                        1/1     11m
statefulset.apps/monitoring-loki-results-cache                          1/1     11m
statefulset.apps/prometheus-monitoring-kube-prometheus-prometheus       1/1     11m
```
