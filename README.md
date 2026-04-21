# Smart Campus – Sensor & Room Management API

A JAX-RS RESTful API built with Jersey 2.41, deployed on Apache Tomcat 9.  
Base URL: `http://localhost:8080/smart-campus/api/v1`

---

## API Overview

The Smart Campus API manages two primary resources:

| Resource | Base Path |
|---|---|
| Rooms | `/api/v1/rooms` |
| Sensors | `/api/v1/sensors` |
| Sensor Readings (sub-resource) | `/api/v1/sensors/{sensorId}/readings` |

### Endpoints Summary

| Method | Path | Description |
|---|---|---|
| GET | `/api/v1` | Discovery / API metadata |
| GET | `/api/v1/rooms` | List all rooms |
| POST | `/api/v1/rooms` | Create a room |
| GET | `/api/v1/rooms/{roomId}` | Get room by ID |
| DELETE | `/api/v1/rooms/{roomId}` | Delete room (blocked if sensors exist) |
| GET | `/api/v1/sensors` | List all sensors (optional `?type=` filter) |
| POST | `/api/v1/sensors` | Register a new sensor |
| GET | `/api/v1/sensors/{sensorId}` | Get sensor by ID |
| GET | `/api/v1/sensors/{sensorId}/readings` | Get all readings for a sensor |
| POST | `/api/v1/sensors/{sensorId}/readings` | Add a new reading for a sensor |

---

## Build & Run Instructions

### Prerequisites
- Java 11+
- Apache Maven 3.6+
- Apache Tomcat 9.x

### Steps

1. Clone the repository:
   ```bash
   git clone https://github.com/<your-username>/smart-campus.git
   cd smart-campus
   ```

2. Build the WAR file:
   ```bash
   mvn clean package
   ```

3. Copy the WAR to Tomcat:
   ```bash
   copy target\smart-campus.war <TOMCAT_HOME>\webapps\smart-campus.war
   ```

4. Start Tomcat:
   ```bash
   set "JAVA_HOME=C:\Program Files\Java\jdk-23"
   set "CATALINA_HOME=<TOMCAT_HOME>"
   <TOMCAT_HOME>\bin\startup.bat
   ```

5. The API is now available at `http://localhost:8080/smart-campus/api/v1`

> In NetBeans: Open Project → select the `smart-campus` folder → Right-click → Run (with Apache Tomcat configured as the server)

---

## Sample curl Commands

### 1. Discovery endpoint
```bash
curl -X GET http://localhost:8080/smart-campus/api/v1
```

### 2. Get all rooms
```bash
curl -X GET http://localhost:8080/smart-campus/api/v1/rooms
```

### 3. Create a new room
```bash
curl -X POST http://localhost:8080/smart-campus/api/v1/rooms \
  -H "Content-Type: application/json" \
  -d '{"id":"HALL-01","name":"Main Hall","capacity":200}'
```

### 4. Create a new sensor linked to a room
```bash
curl -X POST http://localhost:8080/smart-campus/api/v1/sensors \
  -H "Content-Type: application/json" \
  -d '{"id":"OCC-001","type":"Occupancy","status":"ACTIVE","currentValue":0.0,"roomId":"LIB-301"}'
```

### 5. Filter sensors by type
```bash
curl -X GET "http://localhost:8080/smart-campus/api/v1/sensors?type=CO2"
```

### 6. Post a sensor reading
```bash
curl -X POST http://localhost:8080/smart-campus/api/v1/sensors/TEMP-001/readings \
  -H "Content-Type: application/json" \
  -d '{"value":24.7}'
```

### 7. Get all readings for a sensor
```bash
curl -X GET http://localhost:8080/smart-campus/api/v1/sensors/TEMP-001/readings
```

### 8. Attempt to delete a room that has sensors (expect 409)
```bash
curl -X DELETE http://localhost:8080/smart-campus/api/v1/rooms/LIB-301
```

### 9. Attempt to create a sensor with a non-existent roomId (expect 422)
```bash
curl -X POST http://localhost:8080/smart-campus/api/v1/sensors \
  -H "Content-Type: application/json" \
  -d '{"id":"TEMP-999","type":"Temperature","status":"ACTIVE","currentValue":0.0,"roomId":"FAKE-999"}'
```

---

## Report – Answers to Coursework Questions

### Part 1.1 – JAX-RS Resource Lifecycle

By default, JAX-RS creates a **new instance of a resource class for every incoming HTTP request** (per-request lifecycle). This means each request gets its own object, so instance variables are not shared between requests. This design is thread-safe at the instance level but introduces a critical implication for in-memory data management: if data were stored as instance fields inside the resource class, it would be lost after each request. To prevent this, shared state must be stored in a **singleton** (such as the `DataStore` class in this project), which lives for the entire application lifetime. Since multiple requests can hit the singleton concurrently, thread-safe data structures like `ConcurrentHashMap` must be used to prevent race conditions and data corruption.

---

### Part 1.2 – HATEOAS

HATEOAS (Hypermedia as the Engine of Application State) means that API responses include links to related actions and resources, not just data. For example, a response for a room could include a link to its sensors. This is considered a hallmark of advanced REST because it makes the API **self-discoverable**: clients do not need to hard-code URLs or rely solely on external documentation. Instead, they can navigate the API dynamically by following the links provided in responses. This reduces coupling between client and server — if a URL changes, the client adapts by following the new link rather than breaking.

---

### Part 2.1 – Returning IDs vs Full Objects in a List

Returning only IDs is bandwidth-efficient but forces the client to make N additional requests to fetch each room's details (the "N+1 problem"), increasing latency and complexity. Returning full room objects in a single response is more practical for most use cases, as it reduces round trips. However, for very large collections, returning full objects can be expensive in terms of bandwidth and serialization time. A good compromise is pagination or a summary representation (e.g., id + name only), with a link to the full detail endpoint.

---

### Part 2.2 – Is DELETE Idempotent?

Yes, DELETE is idempotent by REST convention. In this implementation, the first DELETE on a room that exists removes it and returns `204 No Content`. If the same DELETE request is sent again, the room no longer exists, so the service returns `404 Not Found`. While the HTTP status code differs between the first and subsequent calls, the **server state is identical** after both — the room is gone. RFC 7231 defines idempotency as the side-effect on the server being the same, not the response code being identical. Therefore, this implementation is correctly idempotent.

---

### Part 3.1 – @Consumes and Content-Type Mismatch

The `@Consumes(MediaType.APPLICATION_JSON)` annotation tells JAX-RS that the endpoint only accepts requests with a `Content-Type: application/json` header. If a client sends data as `text/plain` or `application/xml`, JAX-RS will automatically reject the request with a **415 Unsupported Media Type** response before the method body is even executed. This is handled entirely by the framework, protecting the resource method from receiving data it cannot deserialize.

---

### Part 3.2 – @QueryParam vs Path Segment for Filtering

Using `@QueryParam` (e.g., `GET /sensors?type=CO2`) is the correct approach for filtering because query parameters are semantically designed for **optional, non-hierarchical refinements** of a collection. The path `/api/v1/sensors` already identifies the resource (all sensors); the query parameter narrows the result set. In contrast, embedding the filter in the path (e.g., `/sensors/type/CO2`) implies that `type/CO2` is a distinct resource in the hierarchy, which is semantically incorrect. Query parameters also support multiple filters naturally (e.g., `?type=CO2&status=ACTIVE`), whereas path-based filtering becomes unwieldy with multiple criteria.

---

### Part 4.1 – Sub-Resource Locator Pattern

The Sub-Resource Locator pattern delegates handling of a sub-path to a separate class. Instead of defining all nested routes in one large resource class, the locator method returns an instance of a dedicated class (e.g., `SensorReadingResource`) that handles the `/readings` sub-path. This improves **separation of concerns** — each class has a single responsibility. In large APIs with many nested resources, a monolithic resource class becomes difficult to maintain, test, and understand. Sub-resource classes are independently testable and reusable, and the JAX-RS runtime handles the delegation transparently.

---

### Part 5.2 – HTTP 422 vs 404 for Missing Reference in Payload

A `404 Not Found` typically means the **requested URL/resource does not exist**. When a client POSTs a valid JSON payload to a valid endpoint (e.g., `/api/v1/sensors`) but includes a `roomId` that references a non-existent room, the endpoint itself exists and the request is syntactically valid. The problem is a **semantic/business logic failure** — a referenced entity inside the payload is missing. HTTP 422 Unprocessable Entity is more accurate here because it signals that the server understood the request format but could not process it due to logical errors in the content. Using 404 would mislead the client into thinking the endpoint URL is wrong.

---

### Part 5.4 – Security Risk of Exposing Stack Traces

Exposing raw Java stack traces to API consumers is a significant security risk. An attacker can extract:
- **Class and package names**, revealing the internal architecture and framework versions in use.
- **File names and line numbers**, which can be cross-referenced with known vulnerabilities in specific library versions.
- **Method call chains**, which expose business logic and potential attack vectors such as injection points.
- **Third-party library names and versions**, enabling targeted exploitation of known CVEs.

The global `ExceptionMapper<Throwable>` in this project prevents all of this by catching every unhandled exception and returning only a generic `500 Internal Server Error` message, while logging the full detail server-side only.

---

### Part 5.5 – JAX-RS Filters vs Manual Logging

Using JAX-RS filters for cross-cutting concerns like logging is superior to inserting `Logger.info()` calls in every resource method because:
- **DRY principle**: Logic is defined once and applied globally, avoiding repetition across dozens of methods.
- **Separation of concerns**: Resource methods focus purely on business logic; infrastructure concerns like logging are handled separately.
- **Consistency**: Every request and response is logged uniformly, with no risk of a developer forgetting to add a log statement in a new method.
- **Maintainability**: Changing the logging format or adding request IDs requires editing one class, not every resource method.
