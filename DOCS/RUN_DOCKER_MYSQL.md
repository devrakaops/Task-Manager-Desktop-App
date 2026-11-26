# Run Task Manager in Docker with MySQL

This guide explains how to run the Task Manager application in Docker on a Linux localhost system with MySQL.

It assumes:

- Docker is installed on your Linux machine
- the application source code is already available locally
- you want both the application and MySQL to run in containers

## 1. Prerequisites

Make sure these tools are available:

- Docker
- Git
- Internet access for the first Docker image build

Verify:

```bash
docker --version
git --version
```

Optional but useful:

```bash
docker info
```

If `docker info` fails with a permission error, either run commands with `sudo` or add your user to the Docker group.

## 2. Go to the Project Directory

Open a terminal and move to the project:

```bash
cd /path/to/task-manager
```

Example:

```bash
cd ~/projects/task-manager
```

Check that these files exist:

```bash
ls -la
```

You should see:

- `Dockerfile`
- `pom.xml`
- `src/`

## 3. Create a Docker Network

Create a dedicated bridge network so the application container can reach the MySQL container by name.

```bash
docker network create task-manager-net
```

If it already exists, Docker will report that. That is fine.

## 4. Start MySQL in a Container

Run MySQL with a database and credentials for the application:

```bash
docker run -d \
  --name task-manager-mysql \
  --network task-manager-net \
  -p 3306:3306 \
  -e MYSQL_ROOT_PASSWORD=rootpassword \
  -e MYSQL_DATABASE=taskdb \
  -e MYSQL_USER=taskuser \
  -e MYSQL_PASSWORD=taskpassword \
  mysql:8.4
```

What this does:

- creates a MySQL container named `task-manager-mysql`
- creates the `taskdb` database automatically
- creates an application user named `taskuser`
- exposes MySQL on localhost port `3306`

## 5. Wait for MySQL to Become Ready

Check logs:

```bash
docker logs -f task-manager-mysql
```

Wait until you see a message showing MySQL is ready for connections, then stop log streaming with:

```bash
Ctrl + C
```

You can also verify container status:

```bash
docker ps
```

## 6. Build the Application Docker Image

From the project root, build the app image:

```bash
docker build -t task-manager:latest .
```

This build:

- compiles the Spring Boot application
- packages the JAR
- creates a smaller runtime image

## 7. Run the Application Container

Start the Spring Boot app and connect it to the MySQL container:

```bash
docker run -d \
  --name task-manager-app \
  --network task-manager-net \
  -p 8080:8080 \
  -e DB_URL="jdbc:mysql://task-manager-mysql:3306/taskdb?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC" \
  -e DB_USERNAME="taskuser" \
  -e DB_PASSWORD="taskpassword" \
  -e DB_DRIVER="com.mysql.cj.jdbc.Driver" \
  -e JPA_DIALECT="org.hibernate.dialect.MySQLDialect" \
  task-manager:latest
```

Important:

- use `task-manager-mysql` in the JDBC URL, not `localhost`
- inside Docker, containers communicate through the Docker network and container names

## 8. Check Application Logs

Verify startup:

```bash
docker logs -f task-manager-app
```

Wait until you see messages similar to:

```text
Tomcat started on port 8080
Started TaskManagerApplication
```

Then stop log streaming with:

```bash
Ctrl + C
```

## 9. Open the Application

Once the app starts successfully, open:

- Web UI: `http://localhost:8080/tasks`
- REST API: `http://localhost:8080/api/tasks`
- Actuator Health: `http://localhost:8080/actuator/health`

## 10. Verify Data in MySQL

Open a MySQL shell inside the MySQL container:

```bash
docker exec -it task-manager-mysql mysql -u taskuser -p
```

Enter the password:

```text
taskpassword
```

Then run:

```sql
USE taskdb;
SHOW TABLES;
SELECT * FROM tasks;
```

You should see:

- the `tasks` table
- sample rows inserted by the application at startup

## 11. Test the REST API

You can test the API from your Linux terminal:

```bash
curl http://localhost:8080/api/tasks
```

Create a task:

```bash
curl -X POST http://localhost:8080/api/tasks \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Container smoke test",
    "description": "Verify Docker + MySQL setup",
    "status": "PENDING"
  }'
```

## 12. Stop the Containers

Stop only the app:

```bash
docker stop task-manager-app
```

Stop both:

```bash
docker stop task-manager-app task-manager-mysql
```

## 13. Start the Containers Again Later

If the containers already exist and you only stopped them:

```bash
docker start task-manager-mysql
docker start task-manager-app
```

Check logs again if needed:

```bash
docker logs -f task-manager-app
```

## 14. Remove Containers

If you want to remove them completely:

```bash
docker rm -f task-manager-app task-manager-mysql
```

Remove the Docker network too:

```bash
docker network rm task-manager-net
```

## 15. Important Data Note

With the basic MySQL container command shown above, your MySQL data is stored inside the container.

That means:

- if you remove the MySQL container, your data is lost
- if you only stop and start the container, your data remains

If you want persistent MySQL data across container removal, use a Docker volume.

## 16. Persistent MySQL Storage with a Volume

Create a volume:

```bash
docker volume create task-manager-mysql-data
```

Then run MySQL like this:

```bash
docker run -d \
  --name task-manager-mysql \
  --network task-manager-net \
  -p 3306:3306 \
  -v task-manager-mysql-data:/var/lib/mysql \
  -e MYSQL_ROOT_PASSWORD=rootpassword \
  -e MYSQL_DATABASE=taskdb \
  -e MYSQL_USER=taskuser \
  -e MYSQL_PASSWORD=taskpassword \
  mysql:8.4
```

This is the recommended option for local development because the database survives container recreation.

## 17. Common Problems and Fixes

### Docker permission denied

Either run with `sudo`:

```bash
sudo docker ps
```

Or add your user to the Docker group:

```bash
sudo usermod -aG docker $USER
newgrp docker
```

### MySQL container starts slowly

That is normal on first startup. Check logs:

```bash
docker logs -f task-manager-mysql
```

Only start the app container after MySQL is ready.

### App cannot connect to MySQL

Check:

- both containers are on the same Docker network
- the JDBC URL uses `task-manager-mysql`, not `localhost`
- MySQL username and password match the container environment variables

Useful checks:

```bash
docker ps
docker inspect task-manager-app
docker inspect task-manager-mysql
```

### Port 8080 already in use

Change the host port mapping:

```bash
docker run -d \
  --name task-manager-app \
  --network task-manager-net \
  -p 8081:8080 \
  -e DB_URL="jdbc:mysql://task-manager-mysql:3306/taskdb?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC" \
  -e DB_USERNAME="taskuser" \
  -e DB_PASSWORD="taskpassword" \
  -e DB_DRIVER="com.mysql.cj.jdbc.Driver" \
  -e JPA_DIALECT="org.hibernate.dialect.MySQLDialect" \
  task-manager:latest
```

Then open:

- `http://localhost:8081/tasks`

### Port 3306 already in use

If you already have local MySQL running on Linux, change the host-side mapping:

```bash
docker run -d \
  --name task-manager-mysql \
  --network task-manager-net \
  -p 3307:3306 \
  -e MYSQL_ROOT_PASSWORD=rootpassword \
  -e MYSQL_DATABASE=taskdb \
  -e MYSQL_USER=taskuser \
  -e MYSQL_PASSWORD=taskpassword \
  mysql:8.4
```

The app container can still use:

```text
jdbc:mysql://task-manager-mysql:3306/taskdb
```

because container-to-container traffic still uses the container port.

## 18. Recommended Full Flow

For day-to-day Linux localhost development with Docker and MySQL, this is the typical flow:

```bash
cd /path/to/task-manager
docker network create task-manager-net
docker volume create task-manager-mysql-data

docker run -d \
  --name task-manager-mysql \
  --network task-manager-net \
  -p 3306:3306 \
  -v task-manager-mysql-data:/var/lib/mysql \
  -e MYSQL_ROOT_PASSWORD=rootpassword \
  -e MYSQL_DATABASE=taskdb \
  -e MYSQL_USER=taskuser \
  -e MYSQL_PASSWORD=taskpassword \
  mysql:8.4

docker build -t task-manager:latest .

docker run -d \
  --name task-manager-app \
  --network task-manager-net \
  -p 8080:8080 \
  -e DB_URL="jdbc:mysql://task-manager-mysql:3306/taskdb?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC" \
  -e DB_USERNAME="taskuser" \
  -e DB_PASSWORD="taskpassword" \
  -e DB_DRIVER="com.mysql.cj.jdbc.Driver" \
  -e JPA_DIALECT="org.hibernate.dialect.MySQLDialect" \
  task-manager:latest
```

## 19. Optional Next Step

If you want an easier startup workflow, the next improvement would be a `docker-compose.yml` file so you can bring up both containers with one command.
