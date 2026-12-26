# Architecture

Reception registers a patient and books a doctor. A clinician documents the encounter and orders tests. Staff dispense medication and settle the invoice. Persistent identifiers connect those steps.

```mermaid
sequenceDiagram
  participant UI as React
  participant API as Nginx and Spring MVC
  participant DB as MySQL
  UI->>API: POST /api/v1/appointments with bearer
  API->>DB: Lock patient then doctor
  API->>DB: Check availability and overlaps
  alt conflict
    API-->>UI: 409 with explanation
  else available
    API->>DB: Insert and commit
    API-->>UI: Appointment response
  end
```

React Router loads feature pages on demand. TanStack Query manages remote data. The navigation map filters destinations by role. Spring method security remains authoritative. Nginx serves the built assets, handles SPA paths and proxies the API and readiness probe.

Java sources live under backend/src/main/java/com/coursoin/hms. Controllers validate requests, services implement transactions, Spring Data repositories own queries and DTOs isolate responses from persistence. Authentication and paged results retain distinct response shapes. Inspect /swagger-ui.html on a directly started development API. Production disables OpenAPI by default.

The patient workspace groups records, vital signs, diagnoses, laboratory, medication and billing. Specialties are doctor attributes. Administrators create accounts via POST /api/v1/users. Doctors have clinical access. Reception handles scheduling, stock and billing. Patient-role navigation is limited to notifications. This is a staff application.

JWT access tokens expire after 15 minutes by default. The filter verifies signature, issuer, expiry and current account state. Refresh tokens are random, hashed server-side and rotated under a row lock. Logout requests revocation and clears the browser session and query cache. An existing access token can survive until expiry. Local storage of refresh tokens remains a script injection risk.

## API authentication

Protected requests without valid authentication return 401 and a Bearer challenge. The browser shares one refresh request among concurrent retries. Authenticated callers without permission receive 403.

Login and refresh use separate fixed UTC minute counters per client address. Each allows 10 POST requests by default. Configure AUTH_RATE_LIMIT_REQUESTS_PER_MINUTE and AUTH_RATE_LIMIT_ENABLED in Compose. A full window returns 429 with Retry-After in seconds. The counters are local to one API process and reset on restart. Keep the API private behind the supplied proxy, which replaces forwarded addresses. For multiple instances enforce a shared limit at the trusted gateway. The password reset route group has a separate allowance reserved for future endpoints.
