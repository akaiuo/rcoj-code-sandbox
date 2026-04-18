# RCOJ Code Sandbox

RCOJ Code Sandbox is an online code execution sandbox system implemented in Java and Docker, supporting remote compilation and execution of user-submitted Java code.

## Features

- **Docker Isolated Execution**: Isolates user code within Docker containers to ensure system security.
- **Dual Execution Modes**: Supports both Docker sandbox and local JVM execution modes.
- **Code Compilation and Execution**: Automatically compiles and runs user-submitted Java source code.
- **Multi-input Testing**: Supports batch testing with multiple test cases.
- **Resource Limitation**: Enforces timeout restrictions.
- **Secure Sandbox**: Built-in SecurityManager to restrict file read/write permissions.

## Technology Stack

- Java 17
- Spring Boot
- Docker (Docker Java Client)
- Maven

## Quick Start

### Prerequisites

- JDK 17+
- Docker
- Maven 3.8+

### Build the Project

```bash
./mvnw clean package -DskipTests
```

### Run the Project

```bash
./mvnw spring-boot:run
```

Or run the JAR directly:

```bash
java -jar target/rcoj-code-sandbox-1.0-SNAPSHOT.jar
```

## API Usage

### Health Check

```http
GET /health
```

### Execute Code

```http
POST /executeCode
```

**Headers**:

| Parameter | Description |
|-----------|-------------|
| auth-header | Authentication header name (default: auth) |
| auth-secret | Authentication secret |

**Request Body (ExecuteCodeRequest)**:

```json
{
  "code": "public class Main { public static void main(String[] args) { System.out.println(\"Hello World\"); } }",
  "inputList": [""],
  "lang": "java",
  "time": 1000
}
```

| Field | Description | Type |
|-------|-------------|------|
| code | Java source code | String |
| inputList | Input test cases | List<String> |