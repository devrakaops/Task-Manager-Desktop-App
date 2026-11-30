# Safe Database Connection Guide (Using `application.properties` & Environment Variables)


<img width="1376" height="768" alt="Gemini_Generated_Image_8cc8k78cc8k78cc8" src="https://github.com/user-attachments/assets/cd81bda5-c2f5-461d-ad6d-236d337a4490" />


## 1. The Problem

When building a Java application, data needs to be saved permanently in a database (such as MySQL). To connect the application to the database, we need:

* **Database connection link (URL)**
* **Username**
* **Password**

If we write these real values directly inside `application.properties` (**hardcoding**) and then build the `.jar` file (`mvn clean package`), those sensitive database credentials get packed inside the `.jar` file. Since database access is critical and sensitive, baking real passwords or connection details into a `.jar` file is a security risk and makes changing environments (like dev, testing, or production) difficult.

---

## 2. The Solution: Environment Variables + Bash Shell

Instead of putting real database values in `application.properties`, we put **environment variable placeholders**:

```properties
spring.datasource.url=${DB_URL}
spring.datasource.username=${DB_USERNAME}
spring.datasource.password=${DB_PASSWORD}

```

Before starting the application, we set the actual values in the **Bash shell** as environment variables:

```bash
export DB_URL="jdbc:mysql://<db-host>:3306/<db_name>"
export DB_USERNAME="root"
export DB_PASSWORD="your_secret_password"

```

---

## 3. How It Works When the Application Runs

1. **Clean `.jar` Build:** Your `.jar` file contains only placeholders, not real passwords.
2. **Shell Provides Values:** When you run your application in the Bash shell, it automatically reads `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` from the shell environment.
3. **JDBC Connects:** Using those values and the **JDBC driver**, the application automatically finds where the database is running (locally or on another server) and establishes the connection.

---

## Why This Is the Safest Way

* **No secrets inside the `.jar`:** Passwords are not stored inside the packaged artifact.
* **Easy to change:** You can point to a different database or server simply by changing the Bash environment variables—no need to edit code or rebuild the `.jar`.
* **Environment-friendly:** The same `.jar` can run safely across different servers and environments.
