# Tech

## Stack
- Java 25 (`maven.compiler.release` 25), Maven. Single module at `opendata-madrid/`.
- Lombok 1.18.x (`@Data`, `@Slf4j`), configured as an annotation processor.
- opencsv for CSV, JAXB (Jakarta, `jakarta.xml.bind` 3.0.x + `jaxb-impl` runtime) for XML, Jackson (+ jsr310, jackson-databind-nullable).
- commons-io, SLF4J 1.7 (`slf4j-simple` in tests only).
- Tests: JUnit Jupiter 6 (`org.junit.jupiter`).
- Optional OpenAPI client generation from `https://datos.madrid.es/swagger/openapi.yaml`, only in profile `generate-openapi`. Output goes to `target/generated-sources/openapi`, packages `org.opendata.madrid.{api,model,client}`.

## Commands (run in `opendata-madrid/`)
- Build: `mvn clean package`
- Compile only: `mvn compile`
- Test: `mvn test`, or a single class: `mvn -Dtest=MadridWeatherDataServiceTest test`
- Generate OpenAPI client: `mvn -Pgenerate-openapi generate-sources`

## Conventions
- Use Lombok and SLF4J (`@Slf4j`, `log.debug/error` with `{}` placeholders). Do not use `System.out`.
- Wrap download or parse failures in `OpenDataServiceException`.
- Close resources with try-with-resources. Disconnect `HttpURLConnection` in `finally`.
- Add new dependencies only with a version property or explicit version in `pom.xml`. Match the existing style.
- Source files use tabs or 4 spaces mixed. Follow the style of the file you are editing.
- Keep new code in the existing packages. Avoid new frameworks.

## Testing notes
- Service tests call the live Madrid open data URLs (network required). Assertions such as station counts can break when upstream data changes.
- Offline fixtures are in `src/test/resources` (`horario.csv`, `horario.xml`, `horario.txt`, station CSV). Prefer them for new parsing tests.
- Test classes are package-private, named `<Class>Test`, and use `@BeforeEach` plus `assertEquals`/`assertNotNull`.
