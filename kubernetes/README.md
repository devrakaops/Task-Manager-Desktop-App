
# Practical Lab Guide: Running a Java + MySQL Application on Kubernetes

## Overview

In this practical, you will deploy a Java application and a MySQL database on Kubernetes. The Java application reads database connection details from environment variables (`${DB_URL}`, `${DB_USERNAME}`, `${DB_PASSWORD}` in `application.properties`) and connects to MySQL using the JDBC driver.

---

## Why Each Kubernetes Object Is Used

* **ConfigMap (`java-app-config`):** Stores non-sensitive settings (`DB_URL`, `DB_USERNAME`, `MYSQL_DATABASE`) outside the container image so you can change them without rebuilding.
* **Secret (`mysql-secrets`):** Stores sensitive values (`MYSQL_ROOT_PASSWORD`, `MYSQL_PASSWORD`, `DB_PASSWORD`) separately from plain config files.
* **StorageClass & PVC / VolumeClaimTemplate:** Gives MySQL persistent disk storage so database data survives pod restarts and rescheduling.
* **StatefulSet (`mysql`) + Headless Service (`mysql-headless`):** Keeps MySQL's pod identity (`mysql-0`) and storage stable across restarts.
* **Deployment (`my-java-app`):** Runs stateless Java app replicas, rolls out updates cleanly, and injects environment variables from the ConfigMap and Secret.
* **Service (`my-java-app-service`):** Gives external users or clients a stable network entry point into the Java app pods.

---

## Project Folder Structure

Create a `kubernetes` folder inside your project:

```text
kubernetes/
├── 01-configmap-secret.yaml
├── 02-storage.yaml
├── 03-mysql-statefulset.yaml
├── 04-java-deployment.yaml
└── 05-java-service.yaml

```

---

## Step-by-Step YAML Files

### 1. `kubernetes/01-configmap-secret.yaml`

```yaml
apiVersion: v1
kind: ConfigMap
metadata:
  name: java-app-config
  labels:
    app: my-java-app
data:
  DB_URL: "jdbc:mysql://mysql-0.mysql-headless.default.svc.cluster.local:3306/appdb?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
  DB_USERNAME: "appuser"
  MYSQL_DATABASE: "appdb"
---
apiVersion: v1
kind: Secret
metadata:
  name: mysql-secrets
  labels:
    app: my-java-app
type: Opaque
stringData:
  MYSQL_ROOT_PASSWORD: "ChangeMeRootPassword123!"
  MYSQL_PASSWORD: "ChangeMeAppPassword123!"
  DB_PASSWORD: "ChangeMeAppPassword123!"

```

### 2. `kubernetes/02-storage.yaml`

```yaml
apiVersion: storage.k8s.io/v1
kind: StorageClass
metadata:
  name: standard-local-storage
provisioner: kubernetes.io/no-provisioner
volumeBindingMode: WaitForFirstConsumer
---
apiVersion: v1
kind: PersistentVolumeClaim
metadata:
  name: mysql-shared-pvc
spec:
  storageClassName: standard-local-storage
  accessModes:
    - ReadWriteOnce
  resources:
    requests:
      storage: 10Gi

```

### 3. `kubernetes/03-mysql-statefulset.yaml`

```yaml
apiVersion: v1
kind: Service
metadata:
  name: mysql-headless
  labels:
    app: mysql
spec:
  clusterIP: None
  selector:
    app: mysql
  ports:
    - name: mysql
      port: 3306
      targetPort: 3306
---
apiVersion: apps/v1
kind: StatefulSet
metadata:
  name: mysql
  labels:
    app: mysql
spec:
  serviceName: mysql-headless
  replicas: 1
  selector:
    matchLabels:
      app: mysql
  template:
    metadata:
      labels:
        app: mysql
    spec:
      containers:
        - name: mysql
          image: mysql:8.0
          ports:
            - containerPort: 3306
              name: mysql
          env:
            - name: MYSQL_ROOT_PASSWORD
              valueFrom:
                secretKeyRef:
                  name: mysql-secrets
                  key: MYSQL_ROOT_PASSWORD
            - name: MYSQL_DATABASE
              valueFrom:
                configMapKeyRef:
                  name: java-app-config
                  key: MYSQL_DATABASE
            - name: MYSQL_USER
              valueFrom:
                configMapKeyRef:
                  name: java-app-config
                  key: DB_USERNAME
            - name: MYSQL_PASSWORD
              valueFrom:
                secretKeyRef:
                  name: mysql-secrets
                  key: MYSQL_PASSWORD
          volumeMounts:
            - name: mysql-data
              mountPath: /var/lib/mysql
          readinessProbe:
            exec:
              command:
                - sh
                - -c
                - mysqladmin ping -h 127.0.0.1 -u root -p"$MYSQL_ROOT_PASSWORD"
            initialDelaySeconds: 15
            periodSeconds: 10
            timeoutSeconds: 5
          livenessProbe:
            exec:
              command:
                - sh
                - -c
                - mysqladmin ping -h 127.0.0.1 -u root -p"$MYSQL_ROOT_PASSWORD"
            initialDelaySeconds: 30
            periodSeconds: 15
            timeoutSeconds: 5
  volumeClaimTemplates:
    - metadata:
        name: mysql-data
      spec:
        accessModes:
          - ReadWriteOnce
        storageClassName: standard-local-storage
        resources:
          requests:
            storage: 10Gi

```

### 4. `kubernetes/04-java-deployment.yaml`

```yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: my-java-app
  labels:
    app: my-java-app
spec:
  replicas: 2
  selector:
    matchLabels:
      app: my-java-app
  template:
    metadata:
      labels:
        app: my-java-app
    spec:
      containers:
        - name: my-java-app
          image: my-java-app:1.0
          imagePullPolicy: IfNotPresent
          ports:
            - containerPort: 8080
              name: http
          envFrom:
            - configMapRef:
                name: java-app-config
            - secretRef:
                name: mysql-secrets
          readinessProbe:
            httpGet:
              path: /actuator/health
              port: 8080
            initialDelaySeconds: 20
            periodSeconds: 10
            failureThreshold: 3
          livenessProbe:
            httpGet:
              path: /actuator/health
              port: 8080
            initialDelaySeconds: 40
            periodSeconds: 15
            failureThreshold: 3
          resources:
            requests:
              memory: "256Mi"
              cpu: "250m"
            limits:
              memory: "512Mi"
              cpu: "500m"

```

### 5. `kubernetes/05-java-service.yaml`

```yaml
apiVersion: v1
kind: Service
metadata:
  name: my-java-app-service
  labels:
    app: my-java-app
spec:
  type: NodePort
  selector:
    app: my-java-app
  ports:
    - name: http
      protocol: TCP
      port: 8080
      targetPort: 8080
      nodePort: 30080

```

---

## How to Apply and Verify

1. **Apply the manifests in order:**
```bash
kubectl apply -f kubernetes/01-configmap-secret.yaml
kubectl apply -f kubernetes/02-storage.yaml
kubectl apply -f kubernetes/03-mysql-statefulset.yaml
kubectl apply -f kubernetes/04-java-deployment.yaml
kubectl apply -f kubernetes/05-java-service.yaml

```


2. **Check pods, services, and storage:**
```bash
kubectl get pods,svc,pvc

```


3. **Check Java app logs for database connection:**
```bash
kubectl logs -l app=my-java-app --tail=50

```
