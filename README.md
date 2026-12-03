<img width="769" height="526" alt="image" src="https://github.com/user-attachments/assets/37ae2d98-e732-49d7-94f4-c19ebb763928" />

---
# End-to-End DevSecOps CI/CD & GitOps Pipeline on AWS
```bash
Developer ──▶ Git Push (GitHub) ──▶ Jenkins Webhook
                                        │
        ┌───────────────────────────────┘
        ▼
  [Maven Build] ──▶ [SonarQube] ──▶ [OWASP Scan] ──▶ [Docker Build] ──▶ [Trivy Scan]
                                                                             │
        ┌───────────────────────────────┬────────────────────────────────────┘
        ▼                               ▼
  [Slack Alerts]               [Push Image to Registry]
                                        │
                                        ▼
                            [Update Tag in GitHub]
                                        │
                                        ▼
                            [Argo CD Sync & Deploy]
                                        │
                                        ▼
                            [Kubernetes Application]
                                        │
                                        ▼
                     [Prometheus • Loki • Promtail • Grafana]
                                        │
                                        ▼
                         [Status & Alerts to Developer]

```
