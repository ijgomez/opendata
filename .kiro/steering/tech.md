# Tech

## Stack
- Java 25 (`maven.compiler.release` 25), Maven. Single module at `opendata-madrid/`.
- Lombok 1.18.48 (`@Data`, `@Slf4j`), configured as an annotation processor (`provided` scope).
- The only runtime dependency is `slf4j-api` 2.0.20. `slf4j-simple` 2.0.20 is test-only.
- Own readers in `helpers`: `CsvReader` (CSV), `XmlRecordReader` (XML) and `JsonParser` (CKAN JSON). No opencsv, JAXB or commons-io at runtime. opencsv 5.12.0 stays as a test-only dependency.
- Jackson 2.23.0 (+ jsr310, jackson-databind-nullable) and `jakarta.annotation-api` are declared only in profile `generate-openapi`.
- Tests: JUnit Jupiter 6.1.3 (`org.junit.jupiter`) and jqwik 1.10.2 (property tests), both test scope.
- Versions live in `pom.xml` properties (`lombok.version`, `org.junit.jupiter.version`, `org.slf4j.version`, `jackson.version`, `jqwik.version`).
- Data sets: air quality (stations, data, episodes), weather (stations, data) and building energy consumption. Episodes: `MadridAirQualityEpisodeService` / `Episode`. Energy: `MadridBuildingEnergyDataService` / `EnergyConsumption`.
- URL resolution: `OpenDataService` resolves each resource URL through CKAN `package_show` (`https://datos.madrid.es/api/3/action/package_show?id=<dataset>`, field `ckanPackageShowUrl`) and caches the result. Paginated resources are read page by page using the headers `page`, `pageRecords` and `totalRecords`.
- Optional OpenAPI client generation from `https://datos.madrid.es/swagger/openapi.yaml`, only in profile `generate-openapi`. Output goes to `target/generated-sources/openapi`, packages `org.opendata.madrid.{api,model,client}`.

## Commands (run in `opendata-madrid/`)
- Build: `mvn clean package`
- Compile only: `mvn compile`
- Test (offline, live tests excluded): `mvn test`, or a single class: `mvn -Dtest=MadridBuildingEnergyDataServiceTest test`
- Live tests (network): see "Testing notes".
- Generate OpenAPI client: `mvn -Pgenerate-openapi generate-sources`

## Conventions
- Use Lombok and SLF4J (`@Slf4j`, `log.debug/error` with `{}` placeholders). Do not use `System.out`.
- Wrap download or parse failures in `OpenDataServiceException`.
- Close resources with try-with-resources. Disconnect `HttpURLConnection` in `finally`.
- Add new dependencies only with a version property or explicit version in `pom.xml`. Match the existing style.
- Source files use tabs or 4 spaces mixed. Follow the style of the file you are editing.
- Keep new code in the existing packages. Avoid new frameworks.

## Testing notes
- Tests that call the live Madrid open data URLs are tagged `@Tag("live")` (network required). Assertions such as station counts can break when upstream data changes.
- `maven-surefire-plugin` 3.6.1 reads `<excludedGroups>${excludedGroups}</excludedGroups>`; the POM property `excludedGroups` defaults to `live`, so `mvn test` skips live tests.
- To run live tests (network), override the property and select the group: `mvn test -DexcludedGroups=none -Dgroups=live`.
- Offline fixtures are in `src/test/resources` (`horario.csv`, `horario.xml`, `horario.txt`, `realtime-*`, `accumulated-air.*`, `episodes-*.csv`, `energy-consumption.csv`, `package-show-*.json`, station CSV). Prefer them for new parsing tests. HTTP behavior (resolution, pagination) is tested against a local `HttpServer`.
- Test classes are package-private, named `<Class>Test`, and use `@BeforeEach` plus `assertEquals`/`assertNotNull`.
