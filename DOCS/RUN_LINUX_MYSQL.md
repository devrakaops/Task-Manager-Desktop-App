# Run Task Manager on Linux with MySQL

This guide explains how to run the Task Manager application on a Linux machine using a local MySQL database.

It assumes:

- the application code is already available on your Linux system
- you want to run the app directly on localhost
- MySQL will run on the same Linux machine

## 1. Prerequisites

Install these tools first:

- Java 17 or newer
- MySQL Server 8.x or compatible
- Git
- Internet access for the first Maven build

You can verify the key tools with:

```bash
java -version
javac -version
mysql --version
git --version
```

## 2. Install Java on Linux

If Java is not installed, install OpenJDK 17 or 21.

On Ubuntu or Debian:

```bash
sudo apt update
sudo apt install -y openjdk-21-jdk
```

On Fedora, RHEL, or CentOS:

```bash
sudo dnf install -y java-21-openjdk-devel
```

Verify:

```bash
java -version
javac -version
```

## 3. Install MySQL Server

If MySQL is not installed, install it using your Linux distribution package manager.

On Ubuntu or Debian:

```bash
sudo apt update
sudo apt install -y mysql-server
```

On Fedora, RHEL, or CentOS:

```bash
sudo dnf install -y mysql-server
```

Start and enable MySQL:

```bash
sudo systemctl enable mysql
sudo systemctl start mysql
```

On some systems the service name may be `mysqld` instead of `mysql`:

```bash
sudo systemctl enable mysqld
sudo systemctl start mysqld
```

Check status:

```bash
sudo systemctl status mysql
```

## 4. Create the Database and Application User

Log in to MySQL as root:

```bash
sudo mysql -u root
```

Create the database:

```sql
CREATE DATABASE taskdb;
```

Create a dedicated application user:

```sql
CREATE USER 'taskuser'@'localhost' IDENTIFIED BY 'taskpassword';
GRANT ALL PRIVILEGES ON taskdb.* TO 'taskuser'@'localhost';
FLUSH PRIVILEGES;
EXIT;
```

You can use `root` if you want, but a dedicated application user is safer and closer to real-world practice.

## 5. Move to the Project Directory

Open a terminal and go to the project:

```bash
cd /path/to/task-manager
```

Example:

```bash
cd ~/projects/task-manager
```

Confirm the Maven wrapper exists:

```bash
ls -la
```

You should see:

- `mvnw`
- `pom.xml`
- `src/`

## 6. Make the Maven Wrapper Executable

On Linux, ensure the wrapper script has execute permission:

```bash
chmod +x mvnw
```

## 7. Export MySQL Environment Variables

The application reads database settings from environment variables. Export them in the same terminal session before starting the app.

```bash
export DB_URL="jdbc:mysql://localhost:3306/taskdb?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
export DB_USERNAME="taskuser"
export DB_PASSWORD="taskpassword"
export DB_DRIVER="com.mysql.cj.jdbc.Driver"
export JPA_DIALECT="org.hibernate.dialect.MySQLDialect"
```

Optional: if you want to run on a different port:

```bash
export SERVER_PORT=8080
```

## 8. Start the Application

Run:

```bash
./mvnw spring-boot:run
```

On the first run, Maven will download dependencies. This can take a few minutes depending on your internet connection.

When startup succeeds, you should see log lines similar to:

```text
Tomcat started on port 8080
Started TaskManagerApplication
```

## 9. Open the Application

Once the app is running, open these URLs in your browser:

- Web UI: `http://localhost:8080/tasks`
- REST API: `http://localhost:8080/api/tasks`
- Actuator Health: `http://localhost:8080/actuator/health`

Important:

- When using MySQL, the H2 console is not relevant.
- The app will create the `tasks` table automatically because Hibernate is configured with `ddl-auto=update`.

## 10. Verify Data in MySQL

Open a second terminal and connect to MySQL:

```bash
mysql -u taskuser -p
```

Then run:

```sql
USE taskdb;
SHOW TABLES;
SELECT * FROM tasks;
```

You should see:

- a `tasks` table
- sample task records inserted during application startup

## 11. Run Tests

If you want to run the test suite:

```bash
./mvnw test
```

## 12. Build a JAR File

If you want to build the application instead of running through Spring Boot directly:

```bash
./mvnw clean package
```

Then start the generated JAR:

```bash
java -jar target/task-manager-0.0.1-SNAPSHOT.jar
```

Before running the JAR, make sure the same MySQL environment variables are still exported in your shell.

## 13. Stop the Application

In the terminal where the app is running:

```bash
Ctrl + C
```

## 14. Common Problems and Fixes

### Java command not found

Check Java:

```bash
java -version
```

If missing, install Java and reopen the terminal.

### Permission denied on `./mvnw`

Run:

```bash
chmod +x mvnw
```

### MySQL access denied

Check:

- MySQL is running
- username and password are correct
- the user has permission on `taskdb`

You can test login directly:

```bash
mysql -u taskuser -p
```

### Port 8080 already in use

Use another port:

```bash
export SERVER_PORT=8081
./mvnw spring-boot:run
```

Then open:

- `http://localhost:8081/tasks`

### Application still tries to use H2

Make sure the MySQL environment variables are exported in the same terminal where you start the app:

```bash
echo $DB_URL
echo $DB_USERNAME
echo $DB_DRIVER
echo $JPA_DIALECT
```

## 15. Recommended Startup Flow

For day-to-day Linux localhost development with MySQL, this is the typical flow:

```bash
cd /path/to/task-manager
chmod +x mvnw
export DB_URL="jdbc:mysql://localhost:3306/taskdb?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
export DB_USERNAME="taskuser"
export DB_PASSWORD="taskpassword"
export DB_DRIVER="com.mysql.cj.jdbc.Driver"
export JPA_DIALECT="org.hibernate.dialect.MySQLDialect"
./mvnw spring-boot:run
```

## 16. Optional Improvement

If you do not want to export variables every time, you can place them in your shell profile such as:

- `~/.bashrc`
- `~/.zshrc`

Then reload the shell:

```bash
source ~/.bashrc
```

Use that only if this machine is dedicated for development, because storing database passwords in shell profiles is convenient but less secure.
