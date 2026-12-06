# Implementation Plan: update-dependencies

## Overview

El plan actualiza primero el `pom.xml` con pruebas de caracterización como red de seguridad. Después adapta la lectura de datos al portal real (CSV con BOM y charset, XML actual, hora de Madrid, estado de validación), reduce las dependencias de la librería a `slf4j-api` (lectores propios de CSV y XML con el JDK), añade los episodios de NO2 y ozono y el consumo de energía en edificios municipales, y cierra con pruebas sin red, pruebas de propiedades con `jqwik` y la documentación. El lenguaje de implementación es Java 25 con Maven, en el módulo `opendata-madrid`.

## Tasks

- [ ] 1. Fijar el comportamiento actual antes de cambiar nada
  - [ ] 1.1 Escribir pruebas de caracterización con las fixtures actuales
    - Crear `CharacterizationTest` en `src/test/java/org/opendata/madrid/services` que lea `horario.xml` con `ObjectHelper.toObject(..., Datos.class)` y convierta cada `DatoHorario` con `toMeasures`. Guardar en la prueba, como constantes literales, el número de `Measure`, el primer y último `dateTime`, los valores y los estados esperados.
    - Añadir una comprobación sobre una línea CSV de 56 campos construida en la prueba, con `toMeasures(String[])`, también con constantes literales.
    - Ejecutar con `mvn -Dtest=CharacterizationTest test` sobre el código sin cambios y confirmar que pasa. La tarea 4.7 cambiará solo la lectura del XML, para que use `XmlRecordReader`, y mantendrá las constantes.
    - _Requirements: 4.1, 6.7, 7.7_

- [ ] 2. Actualizar dependencias y plugins del `pom.xml`
  - [ ] 2.1 Actualizar versiones de dependencias y propiedades
    - Subir Lombok a 1.18.48, commons-io a 2.22.0, slf4j-api y slf4j-simple a 2.0.20 (ambos con `org.slf4j.version`), jakarta.xml.bind-api a 4.0.5, jaxb-impl a 4.0.9, jackson-databind y jackson-datatype-jsr310 a 2.23.0 con la propiedad `jackson.version`, jakarta.annotation-api a 3.0.0, jackson-databind-nullable a 0.2.13 y junit-jupiter a 6.1.3.
    - Mantener opencsv 5.12.0 y la versión del proyecto `2.0-SNAPSHOT`. En esta fase se suben todas las versiones, incluidas las de dependencias que la tarea 5.3 quitará después, para que cada paso compile.
    - Añadir `net.jqwik:jqwik` 1.10.2 en ámbito `test` con la propiedad `jqwik.version`.
    - _Requirements: 1.1, 1.3, 1.4, 2.1, 2.2, 3.5_
  - [ ] 2.2 Actualizar plugins y configurar surefire
    - Subir `maven-compiler-plugin` a 3.16.0 y `openapi-generator-maven-plugin` a 7.28.0.
    - Declarar `maven-surefire-plugin` 3.6.1 con `<excludedGroups>live</excludedGroups>`.
    - Mantener `release` 25 y Lombok como procesador de anotaciones con `${lombok.version}`.
    - _Requirements: 1.2, 1.3, 1.5, 3.4, 3.5_
  - [ ] 2.3 Verificar la compilación y corregir incompatibilidades
    - Ejecutar `mvn clean package -DskipTests` y `mvn test`. La prueba de caracterización debe seguir pasando.
    - Si una versión rompe el build y no se arregla con un cambio mínimo de código, volver a la última versión estable que pase y anotar el motivo para el informe de cambios (por ejemplo `jakarta.annotation-api` 2.1.1).
    - Ejecutar `mvn -Pgenerate-openapi generate-sources` con red.
    - _Requirements: 3.1, 3.2, 3.3, 4.2, 4.3_

- [ ] 3. Checkpoint: build con las nuevas versiones
  - Asegurar que `mvn clean package -DskipTests` y `mvn test` pasan. Preguntar al usuario si hay dudas antes de seguir.

- [ ] 4. Adaptar el núcleo de lectura al portal real
  - [ ] 4.1 Ampliar `OpenDataService`
    - Añadir `readCsv(InputStream, Charset, char, boolean, Transform<E>)` que lea con `CsvReader` (tarea 4.6) sobre un `InputStreamReader` del `Charset` indicado.
    - Añadir `downloadCsvData(String, Charset, char, boolean, Transform<E>)` y hacer que la sobrecarga existente delegue en ella con UTF-8.
    - Añadir `downloadXmlRecords(String)` y `readXmlRecords(InputStream)`, que lean los registros con `XmlRecordReader` (tarea 4.4). Dejar `downloadXmlData` hasta la tarea 4.7.
    - En `downloadZipData`, sustituir `FilenameUtils.getExtension` por `getName().toLowerCase(Locale.ROOT).endsWith(".csv")` y hacer que `processCsvFile` use `CsvReader`.
    - Lanzar `OpenDataServiceException` con el código recibido cuando la respuesta HTTP de `downloadCsvData` o `downloadXmlRecords` no sea 200. Mantener `disconnect()` en `finally`.
    - _Requirements: 6.8, 7.8, 8.5, 9.5, 10.2, 10.9, 11.2, 11.9, 12.9, 16.6_
  - [ ] 4.2 Usar la hora de Madrid en `DateTimeHelper`
    - Sustituir `ZoneId.systemDefault()` por una constante `MADRID = ZoneId.of("Europe/Madrid")` en las tres sobrecargas.
    - Añadir `toZonedDateTime(String date, String time)` con formatos `dd/MM/yyyy` y `H:mm`.
    - _Requirements: 10.6, 12.3, 12.4_
  - [ ] 4.3 Añadir la magnitud 431 a `Magnitude`
    - Añadir `METAPARAXILENO(431, "Metaparaxileno", "MPX", Unit.MILLIG_M3)`.
    - _Requirements: 12.5, 12.6, 12.7_
  - [ ] 4.4 Crear `XmlRecordReader`
    - Crear `org.opendata.madrid.helpers.XmlRecordReader` con `readNext()` basado en `XMLStreamReader` del JDK, con DTD y entidades externas desactivados.
    - Devolver un `String[56]` por cada elemento `record` o `Dato_Horario` (sin distinguir mayúsculas ni espacio de nombres), en orden CSV, con cadena vacía para los campos que falten. Ignorar los elementos fuera de un registro y los `Dato_Diario`.
    - _Requirements: 6.5, 7.5, 12.8, 18.1, 18.2, 18.3, 18.4, 18.5, 18.6, 18.7, 18.8_

  - [ ] 4.5 Actualizar `MadridOpenDataService`
    - En `buildMeasure`, asignar `MeasureStatus.V` si el código es `V` y `MeasureStatus.N` en cualquier otro caso, en lugar de `MeasureStatus.valueOf(valid)`.
    - Añadir `toMeasures(List<String[]>)` que llame a `toMeasures(String[])` para cada registro. Dejar `toMeasures(DatoHorario)` hasta la tarea 4.7.
    - _Requirements: 6.5, 7.5, 12.1, 12.2, 12.8, 12.10_

  - [ ] 4.6 Crear `CsvReader`
    - Crear `org.opendata.madrid.helpers.CsvReader` con `readNext()` sobre un `BufferedReader`: separador configurable, campos entrecomillados con separadores y saltos de línea, `""` como comilla, terminadores CRLF, LF y CR, BOM U+FEFF inicial ignorado, línea vacía como registro de un campo vacío, y `IOException` si las comillas no se cierran.
    - _Requirements: 12.9, 17.1, 17.2, 17.3, 17.4, 17.5, 17.6, 17.7, 17.9_

  - [ ] 4.7 Eliminar JAXB y `ObjectHelper`
    - Borrar el paquete `domain/jaxb` (`Datos`, `DatoHorario`, `DatoDiario`), `ObjectHelper`, `DatoHorarioTest` y `DatosTest`. Quitar `toMeasures(DatoHorario)` de `MadridOpenDataService` y `downloadXmlData` de `OpenDataService`.
    - Cambiar `CharacterizationTest` para que lea `horario.xml` con `XmlRecordReader` y compare con las mismas constantes.
    - _Requirements: 4.1, 6.7, 7.7, 16.6_

- [ ] 5. Actualizar los servicios de calidad del aire y meteorología y quitar dependencias
  - [ ] 5.1 Actualizar `MadridAirQualityDataService`
    - Sustituir `URL_BASE` del host antiguo por las constantes de la tabla de URLs del diseño para los datasets 212531 y 300755.
    - Cambiar `readRealTimeCsvData` para usar UTF-8 y la URL 212531-2, y `readRealTimeXmlData` para leer los registros con `downloadXmlRecords` de la URL 212531-1 y convertirlos con `toMeasures(List<String[]>)`.
    - Añadir `readAccumulatedCsvData` y `readAccumulatedXmlData` para el dataset 300755.
    - Eliminar `readRealTimeTxtData`, la constante `URL_BASE` del host antiguo y los imports que dejen de usarse.
    - _Requirements: 6.1, 6.2, 6.3, 6.4, 6.5, 6.6, 6.8, 9.1, 9.2, 9.3, 9.4, 9.5_
  - [ ] 5.2 Actualizar `MadridWeatherDataService`
    - Sustituir `URL_BASE` por las constantes de los datasets 300392 y 300754.
    - Cambiar `readRealTimeCsvData` y `readRealTimeXmlData` (300392) como en el servicio de aire.
    - Añadir `readAccumulatedCsvData` y `readAccumulatedXmlData` para el dataset 300754.
    - Eliminar `readRealTimeTxtData`, la constante `URL_BASE` del host antiguo y los imports que dejen de usarse.
    - No tocar `readHistoricalHourlyData` ni `readHistoricalDailyData`.
    - _Requirements: 7.1, 7.2, 7.3, 7.4, 7.5, 7.6, 7.8, 8.1, 8.2, 8.3, 8.4, 8.5_

  - [ ] 5.3 Quitar las dependencias que ya no se usan del POM
    - Eliminar `opencsv`, `commons-io`, `jakarta.xml.bind-api` y `jaxb-impl` de las dependencias de compilación y ejecución. Declarar `opencsv` con ámbito `test`.
    - Mover `jackson-databind`, `jackson-datatype-jsr310`, `jackson-databind-nullable` y `jakarta.annotation-api` a las dependencias del perfil `generate-openapi`.
    - Comprobar que `mvn dependency:tree -Dscope=runtime` muestra solo `slf4j-api`, que `mvn clean package -DskipTests` y `mvn test` pasan, y que `mvn -Pgenerate-openapi compile` compila el cliente generado. Si `jakarta.annotation-api` 3.0.0 falla, usar 2.1.1.
    - Comprobar con `grep` que `src/main` no importa clases de `com.opencsv`, `org.apache` ni `jakarta`.
    - _Requirements: 3.1, 3.2, 3.3, 4.3, 16.1, 16.2, 16.3, 16.4, 16.5, 16.6_

- [ ] 6. Añadir los episodios de contaminación
  - [ ] 6.1 Crear el modelo `Episode`
    - Crear `org.opendata.madrid.domain.Episode` con `@Data` y los campos `start`, `end`, `episode`, `protocol`, `scenario`, `measure`, `geographicScope`, `categoryA`, `categoryB`, `categoryC`, `categoryEco` y `categoryZero`.
    - _Requirements: 10.4, 10.5, 11.4, 11.6_
  - [ ] 6.2 Crear `MadridAirQualityEpisodeService`
    - Crear la clase en `services`, extendiendo `MadridOpenDataService<Episode>`, con `readNo2Episodes()` y `readOzoneEpisodes()`. Leen CSV en ISO-8859-1 con `;` y saltan la cabecera, con las URLs de los datasets 300403 y 300402.
    - Implementar `toNo2Episodes(String[])` y `toOzoneEpisodes(String[])` con visibilidad de paquete. Ozono decide por `line.length` entre 8 campos (con `PROTOCOLO`) y 7 campos.
    - Registrar con `log.error` y omitir cada línea inválida. Omitir sin registrar las líneas vacías.
    - Usar `OpenDataServiceException` para los fallos de descarga.
    - _Requirements: 10.1, 10.2, 10.3, 10.4, 10.5, 10.6, 10.7, 10.8, 10.9, 11.1, 11.2, 11.3, 11.4, 11.5, 11.6, 11.7, 11.8, 11.9_

- [ ] 7. Checkpoint: lectura adaptada
  - Asegurar que `mvn test` pasa y que la prueba de caracterización sigue igual. Preguntar al usuario si hay dudas antes de seguir.

- [ ] 8. Pruebas sin red y pruebas con red etiquetadas
  - [ ] 8.1 Crear las fixtures en `src/test/resources`
    - Guardar recortes de datos reales (pocas filas, 56 campos, algunas con código `N`): `realtime-air.csv` (UTF-8 con BOM), `realtime-air.xml`, `accumulated-air.csv`, `accumulated-air.xml`, `realtime-weather.csv`, `realtime-weather.xml`.
    - Guardar `episodes-no2.csv` y `episodes-ozone.csv` en ISO-8859-1, con la cabecera corrupta del ozono.
    - _Requirements: 13.1, 13.2, 13.3_
  - [ ] 8.2 Escribir las pruebas sin red de mediciones
    - Crear `MadridAirQualityDataServiceOfflineTest` y `MadridWeatherDataServiceOfflineTest` en `src/test/java/org/opendata/madrid/services`. Leer cada fixture CSV con `readCsv` y cada fixture XML con `readXmlRecords`, incluida la fixture `horario.xml` del formato antiguo.
    - Comprobar que la lista no está vacía, que los valores decimales con punto se leen bien y que una fila con código distinto de `V` produce `MeasureStatus.N`.
    - Seguir el estilo del proyecto: clases privadas del paquete, `@BeforeEach`, `assertEquals` y `assertNotNull`.
    - _Requirements: 6.1, 6.2, 8.4, 9.1, 9.2, 9.4, 12.1, 12.2, 12.9, 12.10, 13.2, 13.3, 13.4, 13.5, 18.1, 18.3_
  - [ ] 8.3 Escribir las pruebas sin red de episodios
    - Crear `MadridAirQualityEpisodeServiceTest`. Leer `episodes-no2.csv` y `episodes-ozone.csv` con `readCsv` e ISO-8859-1.
    - Comprobar tildes, categorías A, B, C, ECO y CERO, la línea de ozono con comas y comillas escapadas, y el protocolo.
    - _Requirements: 10.1, 10.4, 10.5, 10.7, 11.1, 11.4, 11.6, 11.7, 13.1, 13.5_
  - [ ] 8.4 Etiquetar y ajustar las pruebas con red
    - Añadir `@Tag("live")` a las pruebas de `MadridAirQualityDataServiceTest` y `MadridWeatherDataServiceTest` que llaman al portal.
    - Eliminar las pruebas con red de `readRealTimeTxtData`. Añadir pruebas con red para `readAccumulated*`, para el dataset 300392 y para los episodios.
    - _Requirements: 6.1, 6.2, 7.1, 7.2, 8.1, 8.2, 9.1, 9.2, 10.1, 11.1_
  - [ ]* 8.5 Escribir pruebas de ejemplo de configuración y catálogos
    - Comprobar con reflexión que ninguna clase de servicio declara un método `readRealTimeTxtData`.
    - Comprobar que `Magnitude.getByCode` devuelve las magnitudes 431 y 80 a 89, y que `Technique.getByCode` devuelve 6, 8, 38, 47, 48, 59 y 98.
    - Comprobar que ninguna constante de URL de los servicios contiene `mambiente.madrid.es`.
    - Comprobar que `CsvReader` devuelve un registro con un campo vacío para una línea vacía y lanza `IOException` con comillas sin cerrar, y que `XmlRecordReader` lanza excepción con XML mal formado y no resuelve una declaración DOCTYPE.
    - _Requirements: 6.3, 6.4, 6.6, 7.3, 7.4, 7.6, 8.3, 9.3, 10.3, 11.3, 12.5, 12.6, 12.7, 17.6, 17.7, 18.6, 18.7_

- [ ] 9. Pruebas basadas en propiedades con `jqwik`
  - [ ]* 9.1 Escribir la prueba de propiedad del XML y el CSV
    - Crear `MeasureMappingPropertyTest.xmlAndCsvAreEquivalent` con `@Property(tries = 100)`. Generar el registro como XML en formato actual o antiguo, con orden de elementos aleatorio y elementos de cabecera extra, y leerlo con `readXmlRecords`; comparar con la línea CSV equivalente.
    - **Property 1: El XML actual y el CSV producen las mismas mediciones**
    - **Validates: Requirements 6.5, 7.5, 18.1, 18.2, 18.3, 18.4**
  - [ ]* 9.2 Escribir la prueba de propiedad de la hora y la zona
    - Añadir `MeasureMappingPropertyTest.hoursAndZone`. Cambiar `TimeZone.setDefault` y restaurarlo en `finally`.
    - **Property 2: Cada par valor y código produce una medición en su hora**
    - **Validates: Requirements 12.3, 12.4, 12.10**
  - [ ]* 9.3 Escribir la prueba de propiedad del estado
    - Añadir `MeasureMappingPropertyTest.statusFromValidationCode`.
    - **Property 3: El estado de la medición depende solo del código de validación**
    - **Validates: Requirements 12.1, 12.2**
  - [ ]* 9.4 Escribir la prueba de propiedad del punto de muestreo
    - Añadir `MeasureMappingPropertyTest.samplingPointIgnored`.
    - **Property 4: El campo de punto de muestreo no influye en el resultado**
    - **Validates: Requirements 12.8**
  - [ ]* 9.5 Escribir la prueba de propiedad del BOM
    - Crear `CsvReadingPropertyTest.bomInvariance`.
    - **Property 5: El BOM UTF-8 no cambia el resultado de la lectura de CSV**
    - **Validates: Requirements 12.9, 17.5**
  - [ ]* 9.6 Escribir la prueba de propiedad de los errores HTTP
    - Crear `OpenDataServiceHttpPropertyTest.nonOkThrows` con `com.sun.net.httpserver.HttpServer` en `localhost` y estados 400 a 599.
    - **Property 6: Una respuesta HTTP distinta de 200 produce una excepción**
    - **Validates: Requirements 6.8, 7.8, 8.5, 9.5, 10.9, 11.9**
  - [ ]* 9.7 Escribir la prueba de propiedad de ida y vuelta de NO2
    - Crear `EpisodePropertyTest.no2RoundTrip`. Generar fechas, escenarios, textos con tildes y las cinco categorías, escribir la línea en ISO-8859-1 y leerla con `readCsv`.
    - **Property 7: Ida y vuelta de episodios de NO2**
    - **Validates: Requirements 10.1, 10.2, 10.4, 10.5, 10.6, 10.7**
  - [ ]* 9.8 Escribir la prueba de propiedad de ida y vuelta de ozono
    - Añadir `EpisodePropertyTest.ozoneRoundTrip` con líneas de 7 y 8 campos.
    - **Property 8: Ida y vuelta de episodios de ozono**
    - **Validates: Requirements 11.1, 11.2, 11.4, 11.5, 11.6, 11.7**
  - [ ]* 9.9 Escribir la prueba de propiedad de líneas inválidas
    - Añadir `EpisodePropertyTest.invalidLinesSkipped` para NO2 y ozono.
    - **Property 9: Las líneas de episodio inválidas se omiten sin afectar a las válidas**
    - **Validates: Requirements 10.8, 11.8**

  - [ ]* 9.10 Escribir la prueba de propiedad de `CsvReader`
    - Crear `CsvReaderPropertyTest.matchesOpencsv`. Escribir los registros con `CSVWriter` de opencsv (ámbito `test`), con y sin comillas en todos los campos, separador `;` o `,` y terminador LF o CRLF, y comparar con `CsvReader`.
    - **Property 14: `CsvReader` devuelve lo mismo que `opencsv`**
    - **Validates: Requirements 17.1, 17.2, 17.3, 17.4, 17.8**

- [ ] 10. Checkpoint: todas las pruebas
  - Asegurar que `mvn test` pasa con las pruebas sin red. Preguntar al usuario si hay dudas antes de seguir.

- [ ] 11. Añadir el consumo de energía en edificios municipales
  - [ ] 11.1 Crear los enums `SensorType`, `EnergyClass` y `EnergyUnit`
    - Crear los tres enums en `enums` con las constantes y los textos del diseño y un `getByCode(String)` que compare con `equalsIgnoreCase` y lance `IllegalArgumentException` si el valor no existe.
    - _Requirements: 14.4, 14.10, 14.11_
  - [ ] 11.2 Crear el modelo `EnergyConsumption`
    - Crear `org.opendata.madrid.domain.EnergyConsumption` con `@Data` y los campos de la tabla del diseño (`period` como `YearMonth`).
    - _Requirements: 14.4_
  - [ ] 11.3 Crear `MadridBuildingEnergyDataService`
    - Crear la clase en `services`, extendiendo `MadridOpenDataService<EnergyConsumption>`, con `readMonthlyData()` que lea el CSV en UTF-8 con `;`, saltando la cabecera, desde la URL del dataset 300430.
    - Implementar `toEnergyConsumption(String[])` con visibilidad de paquete: omitir y registrar con `log.error` las filas con menos de 20 campos o con año, mes o ID no enteros; dejar en `null` y registrar con `log.warn` los valores de `TIPO`, `CLASE` y `UNIDADES` desconocidos y los números opcionales no numéricos; dejar en `null` los números vacíos.
    - Usar `OpenDataServiceException` para los fallos de descarga.
    - _Requirements: 14.1, 14.2, 14.3, 14.4, 14.5, 14.6, 14.7, 14.8, 14.9, 14.10, 14.11, 14.12, 14.13, 14.14_
  - [ ] 11.4 Escribir la fixture y las pruebas sin red
    - Crear `energy-consumption.csv` en `src/test/resources` (UTF-8 con BOM) con recortes de datos reales: una dirección con salto de línea entre comillas, `EXTERNO` y `kVArh`, un consumo vacío, un consumo negativo, `#N/D` y la unidad `0`.
    - Crear `MadridBuildingEnergyDataServiceTest` que lea la fixture con `readCsv` y compruebe esos casos con `assertEquals` y `assertNotNull`.
    - _Requirements: 14.3, 14.5, 14.7, 14.8, 14.10, 14.11, 14.12, 15.1, 15.2, 15.3_
  - [ ] 11.5 Escribir la prueba con red
    - Añadir en `MadridBuildingEnergyDataServiceTest` una prueba `@Tag("live")` que llame a `readMonthlyData()` y compruebe que la lista no está vacía y que cada elemento tiene `period`, `buildingId` y `sensor`.
    - _Requirements: 14.1, 14.2, 14.14_
  - [ ]* 11.6 Escribir la prueba de propiedad de ida y vuelta de consumo
    - Crear `EnergyConsumptionPropertyTest.roundTrip` con `@Property(tries = 100)`. Escribir la fila con `CSVWriter` de opencsv, con y sin BOM, y leerla con `readCsv`.
    - **Property 10: Ida y vuelta de filas de consumo de energía**
    - **Validates: Requirements 14.1, 14.3, 14.4, 14.5, 14.6, 14.7, 14.8, 14.9, 14.12**
  - [ ]* 11.7 Escribir la prueba de propiedad de los enums
    - Crear `EnergyEnumPropertyTest.caseInsensitive`.
    - **Property 11: Los enums de energía ignoran las mayúsculas**
    - **Validates: Requirements 14.10**
  - [ ]* 11.8 Escribir la prueba de propiedad de filas inválidas
    - Añadir `EnergyConsumptionPropertyTest.invalidRowsSkipped`.
    - **Property 13: Las filas de consumo inválidas se omiten sin afectar a las válidas**
    - **Validates: Requirements 14.13**
  - [ ]* 11.9 Escribir la prueba de propiedad de valores codificados desconocidos
    - Añadir `EnergyConsumptionPropertyTest.unknownCodedValueKeepsRow`.
    - **Property 12: Los valores codificados desconocidos no hacen perder la fila**
    - **Validates: Requirements 14.11**

- [ ] 12. Checkpoint: consumo de energía
  - Asegurar que `mvn test` pasa con las pruebas del consumo de energía. Preguntar al usuario si hay dudas antes de seguir.

- [ ] 13. Documentación y verificación final
  - [ ] 13.1 Actualizar `.kiro/steering/tech.md`
    - Reflejar las versiones nuevas (Lombok, SLF4J 2, JUnit 6.1, `jqwik`), que `slf4j-api` es la única dependencia en ejecución, que Jackson y `jakarta.annotation-api` solo están en el perfil `generate-openapi`, y que se usan lectores propios de CSV y XML en lugar de `opencsv` y JAXB. Reflejar los servicios y dominios nuevos (episodios y consumo de energía), el uso de `@Tag("live")` y el comando para ejecutar las pruebas con red.
    - Actualizar `.kiro/steering/structure.md` (quitar `domain/jaxb` y `ObjectHelper`, añadir `CsvReader` y `XmlRecordReader`) y `.kiro/steering/product.md` (quitar la mención de las clases JAXB `DatoHorario` y `DatoDiario`).
    - _Requirements: 5.4, 16.1_
  - [ ] 13.2 Verificación final e informe de cambios
    - Ejecutar `mvn clean package`, `mvn -Pgenerate-openapi compile`, `mvn dependency:tree -Dscope=runtime` (debe mostrar solo `slf4j-api`) y, con red, `mvn test -DexcludedGroups=none -Dgroups=live`.
    - Comprobar con `git status` que no hay cambios en `target/`, `.idea/`, `.settings/`, `.classpath`, `.project` ni `.factorypath`.
    - Entregar el informe con cada dependencia y plugin (versión anterior y nueva) y el motivo de cualquier versión que no sea la última.
    - _Requirements: 3.1, 3.2, 3.3, 5.1, 5.2, 5.3, 13.5, 15.3, 16.1, 16.5_

## Notes

- Las tareas con `*` son opcionales. Las pruebas de propiedades usan `jqwik` 1.10.2, con al menos 100 iteraciones.
- Las pruebas etiquetadas `live` necesitan red y dependen del estado del portal de datos abiertos.

## Task Dependency Graph

```json{
  "waves": [
    {"id": 0, "tasks": ["1.1"]},
    {"id": 1, "tasks": ["2.1"]},
    {"id": 2, "tasks": ["2.2"]},
    {"id": 3, "tasks": ["2.3"]},
    {"id": 4, "tasks": ["3"]},
    {"id": 5, "tasks": ["4.2", "4.3", "4.4", "4.6", "6.1"]},
    {"id": 6, "tasks": ["4.1"]},
    {"id": 7, "tasks": ["4.5", "6.2"]},
    {"id": 8, "tasks": ["5.1", "5.2"]},
    {"id": 9, "tasks": ["4.7"]},
    {"id": 10, "tasks": ["5.3"]},
    {"id": 11, "tasks": ["7"]},
    {"id": 12, "tasks": ["8.1"]},
    {"id": 13, "tasks": ["8.2", "8.3", "8.4", "8.5"]},
    {"id": 14, "tasks": ["9.1", "9.5", "9.6", "9.7", "9.10"]},
    {"id": 15, "tasks": ["9.2", "9.8"]},
    {"id": 16, "tasks": ["9.3", "9.9"]},
    {"id": 17, "tasks": ["9.4"]},
    {"id": 18, "tasks": ["10"]},
    {"id": 19, "tasks": ["11.1"]},
    {"id": 20, "tasks": ["11.2"]},
    {"id": 21, "tasks": ["11.3"]},
    {"id": 22, "tasks": ["11.4"]},
    {"id": 23, "tasks": ["11.5", "11.6", "11.7"]},
    {"id": 24, "tasks": ["11.8"]},
    {"id": 25, "tasks": ["11.9"]},
    {"id": 26, "tasks": ["12"]},
    {"id": 27, "tasks": ["13.1", "13.2"]}
  ]
}
```
