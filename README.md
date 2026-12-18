# Smart Project Planner (SPP)

**Smart Project Planner** er en multi-tenant webapplikation udviklet som 2. semester eksamensprojekt på Datamatikeruddannelsen (Erhvervsakademi København) med udgangspunkt i casen om **Alpha Solutions**. Applikationen hjælper projektarbejdende virksomheder med at nedbryde projekter i et 4-lags hierarki (**Project → Sub-Project → Task → Sub-Task**), tildele medarbejdere ud fra kompetencer (*skills*) og automatisk beregne samlet timeforbrug samt dagligt timebehov.

---

## Live Applikation & Links

* **Live Azure-applikation:** https://spp-cqh9h6h0h0fkergz.denmarkeast-01.azurewebsites.net/
* **GitHub Repository:** https://github.com/JVWM69/ProjectPlanner
* **GitHub Projects (Scrum Board):** https://github.com/orgs/JVWM69/projects/1

### Test-login (Demo)

Applikationen kan afprøves direkte på Azure med følgende demokonto (eller ved at oprette en ny organisation under *Register*):

* **E-mail:** `test@test.com`
* **Adgangskode:** `54321`

---

## Funktioner

* **Multi-tenancy & roller:** Virksomheder opretter egen organisation og medarbejdere (`CHEF`, `PL`, `EMPLOYEE`) med dataisolering via `HttpSession`.
* **Sikker autentificering:** Adgangskoder hashes med `BCryptPasswordEncoder`, og firma-e-mails autogenereres med kollisionshåndtering (f.eks. `navn2@firma.com`).
* **4-lags projekthierarki:** Samlet visning (*Boxes-in-Boxes*) af hele projekttræet (`Project`, `SubProject`, `Task`, `SubTask`) med oprettelse og sletning.
* **Tids- og ressourceberegning:** Automatisk udregning af samlet timeforbrug og dagligt timebehov pr. opgave og medarbejder samt validering af kompetencer (`Skill`) og daglig kapacitet.
* **Dashboard & Teamoversigt:** Overblik over igangværende projekter, opgaver og medarbejdernes kompetencer.

---

## Softwaremæssige forudsætninger & Tech Stack

For at køre og bygge applikationen lokalt kræves følgende software:

| Teknologi | Version | Formål |
| :--- | :--- | :--- |
| **Java (JDK)** | Java 17 | Backend-sprog (`record`, `sealed interface`, Streams) |
| **Spring Boot** | 4.1.1 | Web MVC, Dependency Injection, `JdbcTemplate` |
| **Apache Maven** | 3.9.16 *(inkl. `./mvnw` wrapper)* | Build-værktøj og dependency management |
| **MySQL Community Server** | 8.0.46 | Relationsdatabase (lokalt og på Azure) |
| **Thymeleaf + HTML5/CSS3/Bootstrap** | Bootstrap 5.3.8 + Thymeleaf | Server-side rendering og UI |
| **Spring Security Crypto (BCrypt)** | Standard med Spring Boot | Hashing og verificering af adgangskoder |
| **H2 Database** | In-memory (MySQL-mode) | Isoleret testdatabase til integrationstests |
| **JUnit 5** | Standard med Spring Boot Test | Unit-, integrations- og performancetests |
| **IntelliJ IDEA** | 2025.3.6.3 | Anvendt IDE |
| **Qodana (Community)** | Via `qodana.yaml` | Statisk kodeanalyse i CI |
| **Microsoft Azure** | App Service + MySQL Flexible Server | Cloud-hosting og drift |

---

## Lokal opsætning og kørsel

### 1. Klon repositoriet

```bash
git clone https://github.com/JVWM69/ProjectPlanner.git
cd ProjectPlanner
```

### 2. Opsæt lokal MySQL-database

1. Opret et tomt schema i MySQL (f.eks. `projectplanner`).
2. Kør DDL- og testdata-scripts fra `src/main/resources/`:
   * `schema.sql` – opretter alle 8 tabeller i 3. normalform (`ORGANIZATION`, `USER`, `SKILL`, `USER_SKILL`, `PROJECT`, `SUB_PROJECT`, `TASK`, `SUB_TASK`).
   * `testdata.sql` – indsætter testdata til lokal udvikling.

### 3. Konfigurér miljøvariabler og Spring Profiles

Projektet adskiller lokal udvikling og produktionsmiljø via konfigurationsfiler:

* **Standard (`application.properties`)** – lokal udvikling mod lokal MySQL-database.
* **Produktion (`application-prod.properties`, `SPRING_PROFILES_ACTIVE=prod`)** – produktionsdrift på Microsoft Azure App Service og Azure Database for MySQL Flexible Server (initialiserer automatisk via `schema-prod.sql`).

Sæt følgende miljøvariabler lokalt (f.eks. i IntelliJ Run Configuration):

```plaintext
URL=jdbc:mysql://localhost:3306/<dit_schema_navn>
USERNAME=<dit_mysql_brugernavn>
PASSWORD=<dit_mysql_password>
```

*(På Azure sættes `SPRING_PROFILES_ACTIVE=prod` samt `PROD_DATABASE_URL`, `PROD_USERNAME` og `PROD_PASSWORD`.)*

### 4. Start applikationen

```bash
./mvnw spring-boot:run
```

*(Eller `mvnw.cmd spring-boot:run` på Windows / via IntelliJ Run Configuration.)*

Åbn derefter browseren på: http://localhost:8080

### 5. Kør automatiserede tests

Testsuiten anvender en in-memory H2-database (`h2init.sql`), så den kan køres uden en lokal MySQL-server:

```bash
./mvnw test
```

---

## Projektstruktur

* `src/main/java/projectplanner/controller` – HTTP-endpoints (`LoginController`, `RegisterController`, `ProjectController`, `CRUDController`)
* `src/main/java/projectplanner/service` – Forretningslogik, brugervalidering (`UserService`), opbygning af projekttræ (`ProjectService`) og tidsberegning (`TimeCalculationService`)
* `src/main/java/projectplanner/Repository` – Databaseadgang via `JdbcTemplate` og `DataClassRowMapper`
* `src/main/java/projectplanner/Model` – Domænemodeller (`Node`, `sealed interface PlanItem`, `Project`, `SubProject`, `Task`, `SubTask`, `Skill`, `Status`)
* `src/main/java/projectplanner/dto` – Data Transfer Objects (`UserDTO`)
* `src/main/java/projectplanner/security` – `SecurityConfig`
* `src/main/java/projectplanner/exceptions` – Egne exception-klasser til fejlhåndtering
* `src/main/resources/` – `templates/` (Thymeleaf), `static/` (CSS/billeder), `schema.sql`, `schema-prod.sql`, `testdata.sql`, `application*.properties`

---

## Team

* Jeppe Øberg – [@jeppeoberg](https://github.com/jeppeoberg)
* William Lehd – [@Will4721](https://github.com/Will4721)
* Valdemar Engelund – [@ValdemarTTE](https://github.com/ValdemarTTE)
* Marcus – [@mali964](https://github.com/mali964)

Se [`CONTRIBUTE.md`](./CONTRIBUTE.md) for retningslinjer til nye udviklere, branching-strategi og CI/CD-workflows.
