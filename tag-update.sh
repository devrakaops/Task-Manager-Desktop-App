
#!/bin/bash

set -e

echo "Starting Kubernetes Deployment Update..."

# Docker Image Details
IMAGE_NAME="dollyjangid/task-manager"
IMAGE_TAG="${BUILD_NUMBER}"

# Kubernetes Deployment File
DEPLOYMENT_FILE="kubernetes/04-java-deployment.yaml"

# Pull Latest Changes from GitHub
echo "Pulling latest changes from GitHub..."

git pull --rebase origin main

# Update Docker Image
echo "Updating Docker image..."

sed -i "s|image:.*|image: ${IMAGE_NAME}:v${IMAGE_TAG}|" "$DEPLOYMENT_FILE"

# Git Commit and Push
echo "Pushing updated deployment file to GitHub..."

git add "$DEPLOYMENT_FILE"

git commit -m "Update Docker image to new tag version v${IMAGE_TAG}"

git push origin main

echo "Kubernetes deployment image updated successfully!"
