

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


