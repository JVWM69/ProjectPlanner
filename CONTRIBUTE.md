# Bidrag til Smart Project Planner (CONTRIBUTE)

Velkommen til teamet! Denne guide beskriver alt, hvad et nyt teammedlem skal vide om arkitektur, arbejdsgange, kodestandarder, test og CI/CD for at bidrage til **Smart Project Planner**.

---

## 1. Kom hurtigt i gang (Onboarding)

1. Sørg for at have **Java 17 (JDK)**, **Maven** (eller brug projektets `./mvnw`-wrapper), **MySQL 8.0.x** og **IntelliJ IDEA** installeret (se eksakte versioner i [`README.md`](./README.md)).
2. Klon repositoriet og skift til udviklingsbranchen `dev`:

```bash
git clone https://github.com/JVWM69/ProjectPlanner.git
cd ProjectPlanner
git checkout dev
```

3. Kør `./mvnw test` (eller `mvn test`) for at verificere, at projektet bygger, og at alle eksisterende unit- og H2-integrationstests består, før du begynder at kode.
4. Sæt lokal database og miljøvariabler (`URL`, `USERNAME`, `PASSWORD`) op som beskrevet i [`README.md`](./README.md).

---

## 2. Agil arbejdsgang & GitHub Projects

Vi arbejder efter Scrum og styrer alle opgaver på vores [GitHub Projects Board](https://github.com/orgs/JVWM69/projects/1).

* **Find en opgave:** Vælg et issue fra kolonnen *Ready* i det aktive sprint, tildel dig selv som *Assignee*, og flyt kortet til *In progress*.
* **User Stories & Acceptkriterier:** Læs altid acceptkriterierne på issuet, før du begynder. En opgave er først klar til review, når acceptkriterierne er opfyldt og testet.
* **Flyt til review:** Når du opretter en Pull Request, flyttes kortet til *In review*. Efter godkendelse og merge flyttes det til *Done*.

---

## 3. Git Branching-strategi & Pull Requests

Vi anvender et Feature Branch Workflow med beskyttede hovedbranches:

* `prod` – Produktionskode. Push/merge hertil trigger automatisk deployment til Microsoft Azure. **Push aldrig direkte til `prod`.**
* `main` – Stabil hovedbranch.
* `dev` – Integrationsbranch til igangværende udvikling.
* `feature/<kort-beskrivelse>` – Opret altid en ny feature branch ud fra `dev` til nye opgaver eller fejlrettelser.

### Regler for Pull Requests (PR) & Code Review

* Opret kun en rigtig PR, når koden kompilerer og virker. Hvis du vil dele uafsluttet arbejde eller have tidlig feedback, skal du oprette en **Draft Pull Request**.
* Pull Requests oprettes mod `dev` (fra din feature branch).
* Kør `./mvnw test` lokalt, og tjek at alle automatiske GitHub Actions-checks er grønne i PR'en.
* Mindst ét andet gruppemedlem skal gennemgå og godkende koden (Code Review), før branchen merges.
* Slet gerne din feature branch efter merge, og husk at køre `git pull origin dev`, før du starter en ny branch.

---

## 4. Arkitektur & Kodestandarder

### Lagdelt arkitektur (3-lags MVC)

Hold skarpt styr på ansvarsfordelingen mellem lagene:

* **`controller`:** Modtager HTTP-requests (`@GetMapping` / `@PostMapping`), håndterer session/redirect og sender data videre til Thymeleaf. Ingen SQL eller tung beregningslogik i controllere.
* **`service`:** Indeholder forretningslogik og validering (f.eks. brugervalidering i `UserService`, træopbygning i `ProjectService` og tidsberegninger i `TimeCalculationService`).
* **`Repository`:** Al SQL og databasekommunikation via `JdbcTemplate` og `DataClassRowMapper`. Brug altid parametriserede queries (`?`) for at undgå SQL injection.
* **`Model` & `dto`:** Brug immutable Java `record`-klasser til domænemodeller (`Project`, `SubProject`, `Task`, `SubTask` implementerer `sealed interface PlanItem`) og `BigDecimal` til lagrede timetal for at undgå afrundingsfejl.

> **Bemærk om pakkenavne (case-sensitivity):** Pakkerne `Repository` og `Model` starter med stort bogstav i den nuværende kodebase. Vær opmærksom på nøjagtig stavning i imports, særligt på Linux-miljøer og i GitHub Actions.

### Sprog & Navngivning

* **Kode, klasser, metoder, variabler, SQL og UI-tekster:** Skrives konsekvent på engelsk.
* **Kommentarer & commits:** Kommentarer må være på engelsk eller dansk – hold dem korte og forklar *hvorfor*, ikke kun *hvad*.
* **Commit-beskeder:** Brug korte, beskrivende beskeder, og referér gerne til issue-nummer (f.eks. `Fix daily hours calculation (#42)`).

### Sikkerhed & Secrets

* **Commit aldrig** kodeord, tokens eller database-URL'er i `application.properties` eller kildekoden. Brug miljøvariabler lokalt og GitHub Secrets / Azure Application Settings i produktion.
* Brug altid `BCryptPasswordEncoder` til hashing og verificering af adgangskoder.
* Beskyt alle bruger- og projektsider med tjek på `HttpSession` (`user_id` og `organization_id`), så data forbliver isoleret pr. organisation.

---

## 5. Test & Kvalitetssikring (CI/CD)

### Krav til tests

* Skriv unit tests til ren forretningslogik og tidsberegninger (JUnit 5).
* Skriv integrationstests med `@SpringBootTest` og `@Sql(scripts = {"classpath:h2init.sql"})` mod vores in-memory H2-database ved ændringer i repositories, services eller controllers.
* Alle tests skal bestå lokalt via `./mvnw test`, før en PR merges.

### Automatiserede workflows (GitHub Actions)

Repositoriet indeholder tre workflows i `.github/workflows/`:

* **Java CI with Maven (`maven.yml`)** – Bygger projektet med JDK 17 og kører testsuiten automatisk ved push og Pull Requests til hovedbranches.
* **Qodana (`main.yml`)** – Kører statisk kodeanalyse baseret på `qodana.yaml` for at fange fejl, warnings og code smells.
* **Azure Deployment (`Azure-deploy.yml`)** – Bygger JAR-fil med JDK 17 og deployer automatisk applikationen til Microsoft Azure App Service ved push/merge til `prod`-branchen.

---

## 6. Dokumentation ved ændringer

* Ændrer du i databasestrukturen, skal `src/main/resources/schema.sql`, `schema-prod.sql`, `testdata.sql` og `src/test/resources/h2init.sql` opdateres i samme PR.
* Opdatér `README.md`, hvis du tilføjer nye miljøvariabler, afhængigheder eller ændrer opsætningskrav.
