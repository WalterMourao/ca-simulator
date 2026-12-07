# Control Access Simulator (`ca-simulator`)

> **Language / Idioma:** **English** | [Português (BR)](README.pt-BR.md)

**Control Access Simulator** is a Spring Boot web application designed as a **generic access control device simulator**. It allows developers and integrators to test access control integrations, device APIs, event flows, and authorization rules locally without needing physical hardware.

At the moment, **Control iD** and **Hikvision** devices are supported for their **most common functionalities**, and the architecture is structured to accommodate additional brands and device types over time.

---

## Supported Brands & Equipment Types

Currently supported in [`EquipmentBrand`](src/main/java/com/controlaccess/models/EquipmentBrand.java) and [`EquipmentType`](src/main/java/com/controlaccess/models/EquipmentType.java):

| Brand | Equipment Types | Scope |
| --- | --- | --- |
| **Control iD** (`CONTROL_ID`) | Turnstile (`TURNSTILE`), Facial Reader (`FACIAL_READER`) | Most common APIs & workflows |
| **Hikvision** (`HIKVISION`) | Turnstile (`TURNSTILE`), Facial Reader (`FACIAL_READER`) | Most common APIs & workflows |

---

## Key Features

- **Multi-brand Device Simulation**
  - **Control iD:** Session/login simulation, generic object management (users, groups, access rules, time zones, time spans), remote user authorization, reports, and access events.
  - **Hikvision:** Authentication, person, card, face, and fingerprint management/simulation, door control simulation, device capabilities/status, event subscriptions, and alarm listening.
- **Web Management Dashboard:** Built with Thymeleaf and Tailwind CSS, running on port `6000`.
- **Equipment Lifecycle & Isolation:** Create, edit, import/export via CSV, and manage per-equipment database schemas and state.
- **HTTP Proxy & Equipment Logging:** Inspect and log requests routed to simulated devices.
- **Groovy Scripting Engine:** Execute custom Groovy scripts at runtime with access to the Spring `ApplicationContext` (`context`), `out`, and `log` (see [`scripts-groovy/exemplo_evento_acesso_aleatorio.groovy`](scripts-groovy/exemplo_evento_acesso_aleatorio.groovy)).

---

## Tech Stack

- **Java 17**
- **Spring Boot 3.2.3** (Web, Data JPA, Validation, Thymeleaf + Layout Dialect)
- **HSQLDB** (embedded file database at `db/simulatorDB`)
- **Tailwind CSS** (standalone CLI via `build-tailwind.sh`)
- **Apache Groovy 4.0.24**
- **Playwright 1.49.0** & **JUnit 5** (unit, integration, and E2E tests)

---

## Getting Started

### Prerequisites

- **JDK 17+**
- **Apache Maven 3.8+**

### Running the Application

1. Clone the repository:
   ```bash
   git clone https://github.com/WalterMourao/ca-simulator.git
   cd ca-simulator
   ```

2. Start the application with Maven:
   ```bash
   mvn spring-boot:run
   ```

3. Open your browser and navigate to:
   ```
   http://localhost:6000
   ```

> **Note:** On first run, HSQLDB will create the local database files under `db/simulatorDB` (ignored by Git).

### Rebuilding Tailwind CSS (Optional)

If you modify Thymeleaf templates or CSS classes, rebuild the stylesheet using the standalone Tailwind CLI script (Linux x64):

```bash
./build-tailwind.sh
```

---

## Running Tests

Run the test suite with Maven:

```bash
mvn test
```

> **Note:** End-to-end tests in `src/test/java/com/controlaccess/e2e/` use Playwright and may require Playwright browser binaries installed on the machine.

---

## Project Structure

```text
.
├── build-tailwind.sh          # Standalone Tailwind CSS build script
├── pom.xml                    # Maven configuration (Java 17 / Spring Boot 3.2.3)
├── scripts-groovy/            # Example Groovy scripts for runtime execution
├── src/
│   ├── main/java/com/controlaccess/
│   │   ├── config/            # Spring, WebMVC, scheduler, and schema configuration
│   │   ├── controllers/       # Web UI & brand-specific simulation REST controllers
│   │   ├── dto/               # Data Transfer Objects (Control iD, Hikvision, UI)
│   │   ├── interceptors/      # Session, auth, and equipment logging interceptors
│   │   ├── models/            # JPA entities and domain models
│   │   ├── proxy/             # Equipment proxy support
│   │   ├── repositories/      # Spring Data & schema-scoped repositories
│   │   └── services/          # Simulation engine, Groovy, CSV, and brand services
│   ├── main/resources/
│   │   ├── application.properties
│   │   └── templates/         # Thymeleaf HTML templates
│   └── test/                  # Unit, integration, and Playwright E2E tests
└── tailwind.config.js         # Tailwind CSS configuration
```

---

## Contributing

Contributions are welcome! Please read [CONTRIBUTING.md](CONTRIBUTING.md) ([Português](CONTRIBUTING.pt-BR.md)) before submitting pull requests.

## License

This project is licensed under the **GNU Affero General Public License v3.0 (AGPL-3.0)** — see the [LICENSE](LICENSE) file for details.
