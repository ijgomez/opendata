# Casos de prueba: actualización de dependencias y nuevos conjuntos de datos

Este documento lista los casos de prueba que existen hoy en `opendata-madrid/src/test/java` y los comandos de verificación del POM y de Maven. Solo se describen casos que existen en el código o que se ejecutan con un comando. Los requisitos están resumidos en [requirements.md](requirements.md).

## Convenciones

- **Tipos:** `offline` (JUnit sin red, con fixtures de `src/test/resources` o un `HttpServer` local), `live` (JUnit con `@Tag("live")`, necesita red), `propiedad` (jqwik), `POM` (inspección de `pom.xml`) y `Maven` (comando).
- Los casos `CMD` son comprobaciones por comando o inspección que no son pruebas JUnit. Se ejecutan a mano y se clasifican como tipo `POM` o `Maven`.
- Las rutas de las clases son relativas a `src/test/java/org/opendata/madrid/`.
- Todos los comandos Maven se ejecutan en `opendata-madrid/`.
- **Propiedad:** los casos `TC-PRP-*` son pruebas jqwik 1.10.2 (ámbito `test`) y se implementaron las tareas opcionales 8.5, 9.1 a 9.12 y 11.6 a 11.9 de `tasks.md`. Cada caso indica el número de propiedad del diseño (P1 a P18) cuando existe. Los generadores se resumen en la columna de pasos. Todas usan 100 iteraciones salvo `nonOkThrows`, que usa 50. Las que usan `HttpServer` lo levantan en `127.0.0.1` con puerto libre. Las propiedades corren con `mvn test` porque no llevan la etiqueta `live`.
- **Fixtures:** las fixtures CSV de mediciones tienen 56 campos por fila. Las de episodios están en ISO-8859-1 y `energy-consumption.csv` está en UTF-8 con BOM.

## 1. Casos de POM y de Maven

| ID | Requisitos | Tipo | Comando o clase | Precondiciones | Pasos | Resultado esperado | Fixture |
|---|---|---|---|---|---|---|---|
| TC-POM-01 | 1.1, 1.2, 1.3, 1.4, 1.5, 2.1, 2.2, 3.4, 3.5 | POM | Inspección de `pom.xml` (opcional: `mvn help:effective-pom`) | POM actualizado | 1. Revisar `<properties>` y los bloques `dependencies`, `build/plugins` y perfil `generate-openapi`. 2. Comprobar que las versiones coinciden con las del informe de cambios y que ninguna es SNAPSHOT, alpha, beta, milestone ni RC. 3. Comprobar que `jackson.version` es la única propiedad de `jackson-databind` y `jackson-datatype-jsr310`. 4. Comprobar `maven.compiler.release` = 25 y que Lombok usa `${lombok.version}` en dependencia y en procesador de anotaciones. 5. Comprobar la versión del proyecto `2.0-SNAPSHOT`. | Todas las versiones son estables, Jackson comparte propiedad, la versión del proyecto no cambia, `release` es 25 y Lombok usa una sola versión. | `pom.xml` |
| TC-MVN-01 | 3.1, 3.4, 4.2, 4.3 | Maven | `mvn clean package -DskipTests` | JDK 25 y acceso al repositorio Maven | 1. Ejecutar el comando. | `BUILD SUCCESS`. Se genera el jar del módulo. | `pom.xml` |
| TC-MVN-02 | 3.2, 4.2, 4.3, 13.5, 15.3 | Maven | `mvn test` | JDK 25. Las pruebas `live` están excluidas por la propiedad `excludedGroups=live`. | 1. Ejecutar el comando. | `BUILD SUCCESS`. Se ejecutan los casos `TC-OFF-*` y `TC-PRP-*` y ningún caso `TC-LIV-*`. | `src/test/resources` |
| TC-MVN-03 | 3.3, 1.5 | Maven | `mvn -Pgenerate-openapi generate-sources` | Red (descarga `https://datos.madrid.es/swagger/openapi.yaml`) | 1. Ejecutar el comando. 2. Revisar `target/generated-sources/openapi`. | `BUILD SUCCESS`. Se generan los paquetes `org.opendata.madrid.api`, `org.opendata.madrid.model` y `org.opendata.madrid.client`. | `openapi.yaml` remoto |
| TC-MVN-04 | 16.5, 16.4, 3.3 | Maven | `mvn -Pgenerate-openapi compile` | Red. Perfil con Jackson, `jackson-databind-nullable` y `jakarta.annotation-api`. | 1. Ejecutar el comando. | `BUILD SUCCESS`. El cliente generado en `org.opendata.madrid.{api,model,client}` y el código de la librería compilan. | `openapi.yaml` remoto |
| TC-MVN-05 | 16.1, 16.2, 16.3 | Maven | `mvn dependency:tree -Dscope=runtime` | Acceso al repositorio Maven | 1. Ejecutar el comando sin perfil. | El árbol muestra solo `org.slf4j:slf4j-api`. No aparecen `opencsv`, `commons-io`, JAXB, Jackson ni `jakarta.annotation-api`. | `pom.xml` |
| TC-MVN-06 | 16.4 | Maven | `mvn -Pgenerate-openapi dependency:tree` | Red | 1. Ejecutar el comando. | El árbol incluye `jackson-databind`, `jackson-datatype-jsr310`, `jackson-databind-nullable` y `jakarta.annotation-api`. | `pom.xml` |
| TC-MVN-07 | 6.1 a 6.3, 7.1 a 7.3, 8.1 a 8.3, 9.1 a 9.3, 10.1, 10.3, 11.1, 11.3, 14.1, 14.2, 14.14, 19.7, 20.6 | Maven | `mvn test -DexcludedGroups=none -Dgroups=live` | Red. El portal responde. | 1. Ejecutar el comando. | Pasan los casos `TC-LIV-*` (ver sección 3). | Datos reales del portal |
| TC-CMD-01 | 16.6 | POM | Buscar imports prohibidos: `Select-String -Path src\main\java -Pattern 'import (com\.opencsv\|org\.apache\|jakarta\|javax\.xml\.bind)' -Recurse` | Código fuente de `src/main` | 1. Ejecutar la búsqueda. 2. Revisar a mano que los imports restantes son del JDK, SLF4J, Lombok o `org.opendata`. | Sin coincidencias. | `src/main/java` |
| TC-CMD-02 | 6.4, 7.4 | POM | Buscar `mambiente.madrid.es` en `src/main` | Código fuente | 1. Buscar el texto con `Select-String`. | Sin coincidencias. | `src/main/java` |
| TC-CMD-03 | 6.6, 7.6, 4.1 | POM | Buscar `readRealTimeTxtData`, `DatoHorario` y `ObjectHelper` en `src/main` | Código fuente | 1. Buscar los tres textos. | Sin coincidencias. | `src/main/java` |
| TC-CMD-04 | 19.9, 6.3, 7.3, 8.3, 9.3, 10.3, 11.3, 14.2 | POM | Buscar `http` en los servicios `MadridAirQuality*`, `MadridWeather*` y `MadridBuildingEnergyDataService` | Código fuente | 1. Buscar literales de URL en las clases de datos. 2. Comprobar que solo hay identificadores de conjunto y llamadas a `resolveResourceUrl`. | Ningún servicio de datos contiene una URL de descarga fija. Las URLs de estaciones e históricos que no usan `package_show` quedan fuera de este caso. | `src/main/java/.../services` |
| TC-CMD-05 | 5.3 | Maven | `git status --short` | Árbol de trabajo tras la actualización | 1. Ejecutar el comando. | No aparecen cambios en `target/`, `.idea/`, `.settings/`, `.classpath`, `.project` ni `.factorypath`. | Repositorio git |
| TC-CMD-06 | 5.4 | POM | Inspección de `.kiro/steering/tech.md`, `structure.md` y `product.md` | Steering actualizado | 1. Comparar las versiones de `tech.md` con las del POM. | Las versiones coinciden con las del POM. | `.kiro/steering/*.md` |
| TC-CMD-07 | 5.1, 5.2 | POM | Inspección del informe de cambios de la tarea 13.2 | Informe entregado | 1. Comprobar que cada dependencia y plugin cambiado lista versión anterior y nueva. 2. Comprobar que cada versión por debajo de la última indica el motivo. | El informe cumple ambos puntos. | Informe de cambios |

## 2. Casos sin red (offline)

### 2.1 Caracterización y mediciones de aire y meteorología

| ID | Requisitos | Tipo | Clase y método | Precondiciones | Pasos | Resultado esperado | Fixture |
|---|---|---|---|---|---|---|---|
| TC-OFF-01 | 4.1, 6.7, 7.7, 12.3, 12.1, 12.2 | offline | `services/CharacterizationTest#testXmlToMeasures` | `MadridOpenDataService` instanciado | 1. Leer `horario.xml` con `readXmlRecords`. 2. Convertir con `toMeasures(List<String[]>)`. 3. Comparar con constantes literales. | 132 registros y 3168 mediciones. Primera medición 2023-01-09 01:00, valor 1.0, estado `V`. Última 2023-01-10 00:00, valor 0.0, estado `N`. Suma 36844.2, 2444 válidas y 724 no válidas. | `horario.xml` |
| TC-OFF-02 | 4.1, 12.1, 12.2, 12.3, 12.10 | offline | `services/CharacterizationTest#testCsvLineToMeasures` | Línea CSV de 56 campos construida en la prueba | 1. Llamar a `toMeasures(String[])`. 2. Comparar con constantes. | 24 mediciones, horas 01:00 a 00:00 del día siguiente, valores `hora * 1.5` (decimal con punto), estado `V` para horas impares y `N` para pares. Región y municipio de Madrid. | Línea construida en el código |
| TC-OFF-03 | 6.1, 12.1, 12.2, 12.8, 12.9, 12.10, 13.4 | offline | `services/MadridAirQualityDataServiceOfflineTest#testRealTimeCsv` | Fixture con BOM | 1. Leer con `readCsv` (UTF-8, `;`, saltar cabecera). 2. Revisar mediciones. | 120 mediciones. La primera fila se lee con BOM (estación `11`, magnitud 12, valor 6.0, `V`). La hora 10 tiene estado `N`. Valores decimales 0.3 y 0.2. | `realtime-air.csv` |
| TC-OFF-04 | 9.1, 9.4, 13.2, 13.4 | offline | `services/MadridAirQualityDataServiceOfflineTest#testAccumulatedCsv` | Fixture CSV acumulada | 1. Leer con `readCsv`. | 120 mediciones. Primer valor 16.0 con estado `V`. La quinta fila, hora 11, tiene estado `N`. | `accumulated-air.csv` |
| TC-OFF-05 | 6.2, 6.5, 12.1, 12.2, 12.10, 13.4, 18.1 | offline | `services/MadridAirQualityDataServiceOfflineTest#testRealTimeXml` | Fixture en formato actual (`Result` y `record`) | 1. Leer con `readXmlRecords`. 2. Convertir con `toMeasures`. | 96 mediciones. Primer valor 6.0 (`V`). La hora 10 tiene estado `N`. Valor decimal 0.3. | `realtime-air.xml` |
| TC-OFF-06 | 9.2, 9.4, 13.2, 13.4, 18.1 | offline | `services/MadridAirQualityDataServiceOfflineTest#testAccumulatedXml` | Fixture XML acumulada | 1. Leer con `readXmlRecords`. 2. Convertir con `toMeasures`. | 120 mediciones. Primer valor 16.0. La quinta fila, hora 11, tiene estado `N`. | `accumulated-air.xml` |
| TC-OFF-07 | 6.1, 6.2, 6.5, 9.4, 18.1 | offline | `services/MadridAirQualityDataServiceOfflineTest#testXmlAndCsvAreEquivalent` | Fixtures CSV y XML del mismo registro | 1. Leer ambas. 2. Comparar `Measure` a `Measure`. | Las mediciones del XML son iguales a las del CSV. | `realtime-air.csv`, `realtime-air.xml` |
| TC-OFF-08 | 6.7, 18.1 | offline | `services/MadridAirQualityDataServiceOfflineTest#testLegacyXml` | Fixture del formato antiguo (`Datos`, `Dato_Horario`) | 1. Leer con `readXmlRecords`. 2. Convertir. | 3168 mediciones. Primer valor 1.0 (`V`). Último estado `N`. | `horario.xml` |
| TC-OFF-09 | 7.1, 8.1, 8.4, 12.1, 12.2, 12.8, 12.9, 12.10, 13.3, 13.4 | offline | `services/MadridWeatherDataServiceOfflineTest#testRealTimeCsv` | Fixture CSV de meteorología | 1. Leer con `readCsv` (UTF-8, `;`). | 120 mediciones. Primera estación `102`, magnitud 81, valor 2.6 y 2.4 (decimales), estado `V`. La hora 10 tiene estado `N`. Fila 2 con valor entero 65.0 (magnitud 82). | `realtime-weather.csv` |
| TC-OFF-10 | 7.2, 8.2, 8.4, 12.8, 12.10, 13.3, 13.4, 18.1, 18.2 | offline | `services/MadridWeatherDataServiceOfflineTest#testRealTimeXml` | Fixture XML en formato actual | 1. Leer con `readXmlRecords`. 2. Convertir. | 96 mediciones. Primer valor 2.6 (`V`). La hora 10 tiene estado `N`. Valor 4.3 en la posición 48. | `realtime-weather.xml` |
| TC-OFF-11 | 7.1, 7.2, 8.1, 8.2, 8.4 | offline | `services/MadridWeatherDataServiceOfflineTest#testXmlAndCsvAreEquivalent` | Fixtures CSV y XML | 1. Leer ambas. 2. Comparar. | Las mediciones del XML son iguales a las del CSV. | `realtime-weather.csv`, `realtime-weather.xml` |
| TC-OFF-12 | 7.7, 18.1 | offline | `services/MadridWeatherDataServiceOfflineTest#testLegacyXml` | Fixture antigua | 1. Leer con `readXmlRecords`. 2. Convertir. | Lista no vacía. Primer valor 1.0. Último estado `N`. | `horario.xml` |

### 2.2 Episodios y consumo de energía

| ID | Requisitos | Tipo | Clase y método | Precondiciones | Pasos | Resultado esperado | Fixture |
|---|---|---|---|---|---|---|---|
| TC-OFF-13 | 10.1, 10.2, 10.4, 10.5, 10.6, 10.7, 13.1 | offline | `services/MadridAirQualityEpisodeServiceTest#testNo2Episodes` | Fixture en ISO-8859-1 | 1. Leer con `readCsv` (ISO-8859-1, `;`) y `toNo2Episodes`. | 5 episodios. El primero: episodio 1, inicio día 11 a las 6:00, fin día 12 minuto 59, escenario `"1"`, medida con tildes `INFORMATIVAS Y RECOMENDACIÓN`, ámbito `TODA LA CIUDAD`, categorías en `false`. El tercero tiene A, B, C, ECO y CERO en `true`. El cuarto tiene escenario `"2"`. | `episodes-no2.csv` |
| TC-OFF-14 | 11.1, 11.2, 11.4, 11.6, 11.7, 13.1 | offline | `services/MadridAirQualityEpisodeServiceTest#testOzoneEpisodes` | Fixture en ISO-8859-1 con cabecera corrupta | 1. Leer con `readCsv` (ISO-8859-1, `;`) y `toOzoneEpisodes`. | 4 episodios. El primero: protocolo `OZONO`, escenario `INFORMACIÓN A LA POBLACIÓN`, inicio 18:00, fin 20:00, ámbito vacío. El segundo conserva comas y comillas escapadas en la medida. | `episodes-ozone.csv` |
| TC-OFF-15 | 10.8, 11.5, 11.8 | offline | `services/MadridAirQualityEpisodeServiceTest#testOzoneWithoutProtocolAndInvalidLines` | Ninguna | 1. Llamar a `toOzoneEpisodes` con 7 campos. 2. Llamar a `toOzoneEpisodes` y `toNo2Episodes` con líneas inválidas o vacías. | La línea de 7 campos produce un episodio con protocolo vacío. Las líneas inválidas devuelven una lista vacía. La prueba no comprueba el registro en el log. | Líneas construidas en el código |
| TC-OFF-16 | 14.1, 14.3, 14.13, 15.1, 15.2, 15.3 | offline | `services/MadridBuildingEnergyDataServiceTest#testReadFixtureSkipsRowWithoutBuildingId` | Fixture UTF-8 con BOM, 7 filas | 1. Leer con `readCsv` y `toEnergyConsumption`. | 6 elementos. Se omite la fila sin identificador de edificio. | `energy-consumption.csv` |
| TC-OFF-17 | 14.4, 14.6, 14.7, 14.10, 15.2 | offline | `services/MadridBuildingEnergyDataServiceTest#testNegativeConsumptionIsKept` | Fixture | 1. Leer la fila 1. | Periodo 2020-03, edificio 209, `Double` en coordenadas, tipo `EXTERNAL`, clase `REACTIVE`, unidad `KVARH` y consumo -1082. | `energy-consumption.csv` |
| TC-OFF-18 | 14.8, 15.2 | offline | `services/MadridBuildingEnergyDataServiceTest#testEmptyConsumptionIsKeptAsNull` | Fixture | 1. Leer la fila 2. | Edificio 772, consumo `null`, unidad `KWH`. | `energy-consumption.csv` |
| TC-OFF-19 | 14.6, 14.10, 15.2 | offline | `services/MadridBuildingEnergyDataServiceTest#testExternoAndKVArhMapIgnoringCase` | Fixture | 1. Leer la fila 3. | `EXTERNO`, `Energía Reactiva` y `kVArh` se asignan a `EXTERNAL`, `REACTIVE` y `KVARH`. Latitud con espacio final leída como `Double`. | `energy-consumption.csv` |
| TC-OFF-20 | 14.5, 15.2 | offline | `services/MadridBuildingEnergyDataServiceTest#testAddressWithLineBreakIsSingleRecord` | Fixture con una dirección que contiene un salto de línea | 1. Leer la fila 4. | Un solo registro. La dirección empieza con `\n`. Distrito `MONCLOA - ARAVACA`, clase `ACTIVE`, consumo 82840.00781. | `energy-consumption.csv` |
| TC-OFF-21 | 14.9, 14.12, 15.2 | offline | `services/MadridBuildingEnergyDataServiceTest#testNotAvailableBuildingTypeIsKeptAsText` | Fixture | 1. Leer la fila 5. | Edificio 9999. Tipo y nombre `#N/D` como texto. Distrito, coordenada X y latitud `null`. Clase `GAS`. | `energy-consumption.csv` |
| TC-OFF-22 | 14.11, 15.2 | offline | `services/MadridBuildingEnergyDataServiceTest#testUnknownUnitZeroLeavesUnitEmpty` | Fixture | 1. Leer la fila 6. | Periodo 2026-02, edificio 1131. Unidad `null`, tipo de sensor `EXTERNAL`, consumo 361397. La prueba no comprueba la advertencia en el log. | `energy-consumption.csv` |

### 2.3 Lectores propios (`helpers`)

| ID | Requisitos | Tipo | Clase y método | Precondiciones | Pasos | Resultado esperado | Fixture |
|---|---|---|---|---|---|---|---|
| TC-OFF-23 | 17.1, 17.4 | offline | `helpers/CsvReaderTest#readsSeparatorsAndTerminators` | Texto en memoria | 1. Leer texto con CRLF, LF y CR. | Los registros se separan en los tres terminadores. | Texto en el código |
| TC-OFF-24 | 17.1 | offline | `helpers/CsvReaderTest#configurableSeparator` | Texto en memoria | 1. Leer `a,b;c` con la coma como separador. | Resultado `a` y `b;c`: solo separa el carácter configurado. | Texto en el código |
| TC-OFF-25 | 17.2, 17.3 | offline | `helpers/CsvReaderTest#quotedFields` | Texto en memoria | 1. Leer campos entre comillas con separadores, saltos de línea y comillas dobles, y un campo con comillas parciales (`"x"y`). | Separadores y saltos se conservan. `""` produce una comilla. `"x"y` produce `xy`. Un campo final vacío produce `""`. | Texto en el código |
| TC-OFF-26 | 17.8 | offline | `helpers/CsvReaderTest#quoteInsideUnquotedFieldIsLiteral` | Texto en memoria | 1. Leer un campo sin comillas con una comilla en medio. | La comilla se conserva como carácter literal. | Texto en el código |
| TC-OFF-27 | 12.9, 17.5 | offline | `helpers/CsvReaderTest#leadingBomIgnored` | Texto con U+FEFF inicial | 1. Leer el texto. | El BOM no aparece en el primer campo. | Texto en el código |
| TC-OFF-28 | 17.6 | offline | `helpers/CsvReaderTest#emptyLineIsOneEmptyField` | Texto con línea vacía | 1. Leer el texto. | La línea vacía produce un registro con un campo vacío. | Texto en el código |
| TC-OFF-29 | 17.7 | offline | `helpers/CsvReaderTest#unclosedQuoteThrows` | Texto con comillas sin cerrar | 1. Leer el texto. | Se lanza `IOException`. | Texto en el código |
| TC-OFF-30 | 18.1, 18.3, 6.7, 7.7 | offline | `helpers/XmlRecordReaderTest#readsLegacyFixture` | Fixture antigua | 1. Crear `XmlRecordReader` y llamar a `readNext()`. | Registro de 56 posiciones con provincia `28`, municipio `079`, estación `004`, punto de muestreo `28079004_1_38`, año `2023`, H01 `1` y V01 `V`. | `horario.xml` |
| TC-OFF-31 | 18.1, 18.2, 18.3, 18.4, 12.8 | offline | `helpers/XmlRecordReaderTest#readsCurrentFormatWithMissingFields` | XML en memoria con campos ausentes y un elemento `other` fuera de `record` | 1. Leer un registro. 2. Llamar a `readNext()` de nuevo. | Los campos ausentes (incluida la estación y el punto de muestreo) son cadenas vacías. Los campos presentes se colocan en su posición (DIA en 7, H24 en 54, V24 en 55). El segundo `readNext()` devuelve `null`. | XML en el código |
| TC-OFF-32 | 18.7 | offline | `helpers/XmlRecordReaderTest#malformedXmlThrows` | XML mal formado | 1. Llamar a `readNext()`. | Se lanza `XMLStreamException`. La prueba no comprueba la conversión a `OpenDataServiceException` en los servicios. | XML en el código |
| TC-OFF-33 | 19.6 | offline | `helpers/JsonParserTest#parsesObjectsListsAndScalars` | JSON en memoria | 1. Analizar objetos, listas, cadenas, números, booleanos y `null`. | El árbol coincide con el esperado. | JSON en el código |
| TC-OFF-34 | 19.6 | offline | `helpers/JsonParserTest#parsesEscapesAndUnicode` | JSON con escapes | 1. Analizar texto con `\n`, `\"` y `\uXXXX`. | Los caracteres escapados se decodifican. | JSON en el código |
| TC-OFF-35 | 19.5, 19.6 | offline | `helpers/JsonParserTest#malformedJsonThrowsIOException` | JSON mal formado | 1. Analizar el texto. | Se lanza `IOException`. | JSON en el código |

### 2.4 Resolución con `package_show` (requisito 19)

Todas las pruebas usan un `HttpServer` local que sustituye a `ckanPackageShowUrl`.

| ID | Requisitos | Tipo | Clase y método | Precondiciones | Pasos | Resultado esperado | Fixture |
|---|---|---|---|---|---|---|---|
| TC-OFF-36 | 19.1, 19.2, 19.7, 19.8 | offline | `services/OpenDataServiceResolverTest#resolvesCsvAndXmlIgnoringOtherFormats` | Servidor local con la respuesta del conjunto 212531 | 1. Llamar a `resolveResourceUrl` con `CSV` y con `XML`. 2. Revisar la consulta recibida. | Devuelve las URLs de `ciudadesabiertas.madrid.es` (`calair_tiemporeal.csv?pageSize=5000` y `.xml?pageSize=5000`). La consulta es `id=212531-0-calidad-aire-tiempo-real`. | `package-show-212531.json` |
| TC-OFF-37 | 19.2 | offline | `services/OpenDataServiceResolverTest#formatIsCaseInsensitive` | Servidor local | 1. Resolver con el formato `csv` en minúscula. | Devuelve la URL del recurso CSV. | `package-show-212531.json` |
| TC-OFF-38 | 19.2, 19.3, 19.7 | offline | `services/OpenDataServiceResolverTest#resolvesCsvWhenOtherFormatsComeFirst` | Servidor local con recursos de otros formatos antes del CSV | 1. Resolver los conjuntos 300403 y 300430 con `CSV`. | Devuelve `JUEGO_DATOS_activacion_protocolo_NO2.csv` y `datos-abiertos_consumo-energia-edificios.csv`. | `package-show-300403.json`, `package-show-300430.json` |
| TC-OFF-39 | 19.2, 19.3 | offline | `services/OpenDataServiceResolverTest#apiPdfAndJsonAreNotReturnedAsCsvOrXml` | Respuesta con recursos JSON, XML y CSV | 1. Resolver `CSV` y `XML`. | Devuelve `http://x/data.csv` y `http://x/data.xml`. | JSON en el código |
| TC-OFF-40 | 19.2, 19.5 | offline | `services/OpenDataServiceResolverTest#doesNotResolveApiPdfOrJsonOnlyDatasetAsCsv` | Conjunto con recursos `API`, `PDF` o `JSON` solamente | 1. Resolver `CSV` y `XML`. | Se lanza `OpenDataServiceException` en ambos casos. | JSON en el código |
| TC-OFF-41 | 19.4 | offline | `services/OpenDataServiceResolverTest#cachesResolvedUrlWithASingleRequest` | Servidor local con contador | 1. Resolver dos veces el mismo conjunto y formato. | Las dos URLs son iguales y el servidor recibe una sola petición. | `package-show-212531.json` |
| TC-OFF-42 | 19.5 | offline | `services/OpenDataServiceResolverTest#failsOnServerError` | Servidor que responde 500 | 1. Resolver. | `OpenDataServiceException` con `500` en el mensaje. | Ninguna |
| TC-OFF-43 | 19.5 | offline | `services/OpenDataServiceResolverTest#failsOnMalformedJson` | Servidor con JSON mal formado | 1. Resolver. | `OpenDataServiceException`. | JSON en el código |
| TC-OFF-44 | 19.5 | offline | `services/OpenDataServiceResolverTest#failsWhenSuccessIsFalse` | Respuesta con `success=false` | 1. Resolver. | `OpenDataServiceException`. | JSON en el código |
| TC-OFF-45 | 19.5 | offline | `services/OpenDataServiceResolverTest#failsWhenFormatDoesNotExist` | Conjunto 300403 sin recurso XML | 1. Resolver `XML`. | `OpenDataServiceException` cuyo mensaje contiene `XML`. | `package-show-300403.json` |

### 2.5 Paginación (requisito 20)

Todas las pruebas usan un `HttpServer` local que sirve páginas con las cabeceras `page`, `pageRecords` y `totalRecords`.

| ID | Requisitos | Tipo | Clase y método | Precondiciones | Pasos | Resultado esperado | Fixture |
|---|---|---|---|---|---|---|---|
| TC-OFF-46 | 20.1, 20.2, 20.5 | offline | `services/OpenDataServicePagingTest#csvPagesAreConcatenatedInOrderSkippingEveryHeader` | Recurso CSV de 3 páginas con un campo entrecomillado con salto de línea | 1. Llamar a `downloadCsvData` con `/ok.csv?x=1`. | Filas `101, 102, 201, 202, 301, 302` en orden, sin cabeceras repetidas. Una fila contiene `line1\nline2`. Tres peticiones: `/ok.csv?x=1`, `&page=2` y `&page=3`. | Respuestas generadas en la prueba |
| TC-OFF-47 | 20.1, 20.2 | offline | `services/OpenDataServicePagingTest#xmlPagesAreConcatenatedInOrder` | Recurso XML de 3 páginas | 1. Llamar a `downloadXmlRecords`. | Registros `101` a `302` en orden y tres peticiones. | Respuestas generadas en la prueba |
| TC-OFF-48 | 20.4 | offline | `services/OpenDataServicePagingTest#withoutTotalRecordsOnlyOneRequestIsMade` | Respuesta sin la cabecera `totalRecords` | 1. Leer el recurso. | Dos filas (`101`, `102`) y una sola petición. | Respuestas generadas en la prueba |
| TC-OFF-49 | 20.3 | offline | `services/OpenDataServicePagingTest#earlyEmptyPageThrows` | Página con `pageRecords` igual a 0 antes del total | 1. Leer el CSV y el XML. | `OpenDataServiceException` en ambos. | Respuestas generadas en la prueba |
| TC-OFF-50 | 20.3 | offline | `services/OpenDataServicePagingTest#sumDifferentFromTotalThrows` | Suma de `pageRecords` distinta de `totalRecords` | 1. Leer el CSV y el XML. | `OpenDataServiceException` en ambos. | Respuestas generadas en la prueba |
| TC-OFF-51 | 20.3 | offline | `services/OpenDataServicePagingTest#moreThan1000PagesThrows` | Recurso que necesita más de 1000 páginas | 1. Leer el CSV. | `OpenDataServiceException` con 1001 peticiones como máximo. | Respuestas generadas en la prueba |

### 2.6 Configuración y catálogos (`ConfigurationAndCatalogTest`)

Clase `ConfigurationAndCatalogTest` (tarea 8.5), en `org/opendata/madrid/`. No usa fixtures ni red. Los casos `TC-OFF-56`, `TC-OFF-57` y `TC-OFF-58` repiten con otro texto los casos `TC-OFF-28`, `TC-OFF-29` y `TC-OFF-32`.

| ID | Requisitos | Tipo | Clase y método | Precondiciones | Pasos | Resultado esperado | Fixture |
|---|---|---|---|---|---|---|---|
| TC-OFF-52 | 6.6, 7.6 | offline | `ConfigurationAndCatalogTest#noServiceDeclaresReadRealTimeTxtData` | Lista de ocho clases: `OpenDataService`, `MadridOpenDataService` y los servicios de aire (datos, episodios, estaciones), energía y meteorología (datos, estaciones) | 1. Recorrer con reflexión `getDeclaredMethods()` de cada clase. 2. Buscar el nombre `readRealTimeTxtData`. | Ninguna clase declara ese método. | Clases del módulo |
| TC-OFF-53 | 12.5 (solo 431), 12.6 | offline | `ConfigurationAndCatalogTest#magnitudeCatalogContainsExpectedCodes` | Ninguna | 1. Llamar a `Magnitude.getByCode` con 431, 80, 81, 82, 83, 86, 87, 88 y 89. 2. Comprobar el código devuelto. | Cada llamada devuelve una constante no nula con el mismo código. La prueba omite 84 y 85, que no existen en el catálogo, y no comprueba el resto de magnitudes de aire. | Enum `Magnitude` |
| TC-OFF-54 | 12.7 | offline | `ConfigurationAndCatalogTest#techniqueCatalogContainsExpectedCodes` | Ninguna | 1. Llamar a `Technique.getByCode` con 6, 8, 38, 47, 48, 59 y 98. | Cada llamada devuelve una constante no nula con el mismo código. | Enum `Technique` |
| TC-OFF-55 | 6.4, 7.4 | offline | `ConfigurationAndCatalogTest#noSourceReferencesMambienteHost` | Directorio `src/main` accesible desde el directorio de trabajo | 1. Recorrer todos los ficheros regulares de `src/main`. 2. Buscar el texto `mambiente.madrid.es`. | Ningún fichero lo contiene. | `src/main` |
| TC-OFF-56 | 17.6 | offline | `ConfigurationAndCatalogTest#csvEmptyLineYieldsOneEmptyField` | Texto en memoria | 1. Leer con `CsvReader` (`;`) el texto `"\n"`. | Un registro con un campo igual a `""`. | Texto en el código |
| TC-OFF-57 | 17.7 | offline | `ConfigurationAndCatalogTest#csvUnclosedQuoteThrowsIOException` | Texto en memoria | 1. Llamar a `readNext()` sobre `a;"unclosed`. | Se lanza `IOException`. | Texto en el código |
| TC-OFF-58 | 18.7 (solo el lector) | offline | `ConfigurationAndCatalogTest#xmlMalformedThrows` | XML con la etiqueta `provincia` sin cerrar | 1. Llamar a `readNext()` en `XmlRecordReader`. | Se lanza una excepción (la prueba acepta cualquier `Exception`). No se comprueba la conversión a `OpenDataServiceException` en los servicios. | XML en el código |
| TC-OFF-59 | 18.6 | offline | `ConfigurationAndCatalogTest#xmlDoctypeIsNotResolved` | Fichero temporal con el texto `TOPSECRET` | 1. Crear un XML con `DOCTYPE` y una entidad externa `SYSTEM` que apunta al fichero, usada en `provincia`. 2. Llamar a `readNext()`. | O bien se lanza una excepción, o bien el primer campo del registro no contiene `TOPSECRET`. El fichero se borra al terminar. | XML en el código |

### 2.7 Propiedades (jqwik)

Los casos `TC-PRP-*` son de tipo `propiedad`. Los requisitos validados salen de las líneas `Validates` de `tasks.md` (tareas 9.x y 11.6 a 11.9). La columna de precondiciones recoge las iteraciones y la columna de pasos resume los generadores. Las propiedades de `OpenDataService` usan un `HttpServer` local.

| ID | Requisitos | Tipo | Clase y método | Precondiciones | Pasos | Resultado esperado | Fixture |
|---|---|---|---|---|---|---|---|
| TC-PRP-01 | 6.5, 7.5, 18.1, 18.2, 18.3, 18.4 | propiedad | `services/MeasureMappingPropertyTest#xmlAndCsvAreEquivalent` (P1, tarea 9.1) | 100 iteraciones | 1. Generar formato antiguo o actual, estación 1 a 60, magnitud entre 1, 6, 7, 8, 9, 10, 12 y 14, fecha de 2015 a 2035 con día 1 a 28, 24 valores enteros de 0 a 999 y 24 códigos `V` o `N`. 2. Generar de 0 a 3 elementos extra dentro del registro y mezclar el orden de todos los elementos con una semilla. 3. Escribir el XML (`Datos_Horarios/Dato_Horario` o `Result/records/record`). 4. Leerlo con `readXmlRecords` y convertirlo con `toMeasures(List<String[]>)`. 5. Convertir la línea CSV equivalente de 56 campos. | Un registro y 24 mediciones. La lista del XML es igual a la del CSV. No genera campos ausentes ni nombres con mayúsculas mezcladas. | Generada |
| TC-PRP-02 | 12.3, 12.4, 12.10 | propiedad | `services/MeasureMappingPropertyTest#hoursAndZone` (P2, tarea 9.2) | 100 iteraciones. Restaura la zona horaria por defecto en `finally`. | 1. Generar la misma línea de 56 campos que en TC-PRP-01. 2. Generar una zona por defecto entre `UTC`, `America/New_York`, `Asia/Tokyo`, `Europe/Madrid` y `Pacific/Auckland`. 3. Fijar `TimeZone.setDefault`. 4. Llamar a `toMeasures(String[])`. | 24 mediciones. La hora H(h+1) es la medianoche de `Europe/Madrid` más h+1 horas (mismo instante), con zona `Europe/Madrid`, el valor generado y estado `V` o `N` según el código. Los valores son enteros: los decimales se prueban en los casos de ejemplo. | Generada |
| TC-PRP-03 | 12.1, 12.2 | propiedad | `services/MeasureMappingPropertyTest#statusFromValidationCode` (P3, tarea 9.3) | 100 iteraciones | 1. Generar un código entre `V`, `v`, `N`, `n`, vacío, espacios, `" V"`, `"V "`, `VV`, tabulador y salto de línea, o una cadena de hasta 5 caracteres. 2. Llamar a `buildMeasure` con ese código. | Una medición. Estado `V` solo si el código es exactamente `V`. Cualquier otro valor da `N`. | Generada |
| TC-PRP-04 | 12.8 | propiedad | `services/MeasureMappingPropertyTest#samplingPointIgnored` (P4, tarea 9.4) | 100 iteraciones | 1. Generar la línea de 56 campos. 2. Sustituir el campo 5 (punto de muestreo) por vacío, texto aleatorio de hasta 20 caracteres, partes alfanuméricas unidas por `_` o texto con `\|` y `:`. 3. Convertir ambas líneas. | Las 24 mediciones son iguales con cualquier valor del punto de muestreo. | Generada |
| TC-PRP-05 | 12.9, 17.5 | propiedad | `helpers/CsvReadingPropertyTest#bomInvariance` (P5, tarea 9.5) | 100 iteraciones | 1. Generar de 0 a 6 filas con 1 a 5 campos de hasta 8 caracteres del alfabeto `abcXYZ019`, espacio, `;`, `"`, salto de línea, `,`, `á` y `ñ`. 2. Escribir todos los campos entre comillas con `;` y LF, en UTF-8. 3. Leer con `CsvReader` el texto con y sin el BOM `EF BB BF`. | Ambas lecturas son iguales y coinciden con las filas generadas. | Generada |
| TC-PRP-06 | 6.8, 7.8, 8.5, 9.5, 10.9, 11.9 | propiedad | `services/OpenDataServiceHttpPropertyTest#nonOkThrows` (P6, tarea 9.6) | 50 iteraciones. `HttpServer` que responde el estado generado sin cuerpo. | 1. Generar un estado HTTP de 400 a 599. 2. Llamar a `downloadCsvData` sobre una instancia de `OpenDataService` con esa URL. 3. Llamar a `downloadXmlRecords` con la misma URL. | Ambas llamadas lanzan `OpenDataServiceException` y el mensaje contiene el estado. La prueba usa `OpenDataService` directamente, no cada servicio de datos. | Servidor local |
| TC-PRP-07 | 10.1, 10.2, 10.4, 10.5, 10.6, 10.7 | propiedad | `services/EpisodePropertyTest#no2RoundTrip` (P7, tarea 9.7) | 100 iteraciones | 1. Generar inicio y fin (año 2018 a 2030, día 1 a 28, hora 0 a 23, minuto 0 a 59), escenario entre `1`, `2`, `3`, `4` y `ALERTA`, medida y ámbito de 1 a 12 caracteres con tildes, `;` y comillas (sin espacios en los extremos), cinco categorías booleanas y episodio de 0 a 999. 2. Escribir la línea de 13 campos entre comillas en ISO-8859-1, con fechas `dd/MM/yyyy` y horas `H:mm`. 3. Leer con `readCsv` y `toNo2Episodes`. | Un único `Episode` igual al esperado (fechas con zona `Europe/Madrid`, protocolo vacío, categorías `1` o vacío). | Generada |
| TC-PRP-08 | 11.1, 11.2, 11.4, 11.5, 11.6, 11.7 | propiedad | `services/EpisodePropertyTest#ozoneRoundTrip` (P8, tarea 9.8) | 100 iteraciones | 1. Generar fechas y episodio como en TC-PRP-07, escenario `INFORMACIÓN A LA POBLACIÓN` o `ALERTA`, medida, protocolo y un booleano que elige 8 o 7 campos. 2. Escribir la línea en ISO-8859-1. 3. Leer con `readCsv` y `toOzoneEpisodes`. | Un único `Episode` igual al esperado. Protocolo vacío con 7 campos. Ámbito vacío y categorías en `false`. | Generada |
| TC-PRP-09 | 10.8, 11.8 | propiedad | `services/EpisodePropertyTest#invalidLinesSkipped` (P9, tarea 9.9) | 100 iteraciones | 1. Generar de 1 a 20 líneas de tipo válida, con pocos campos, episodio no entero, fecha inválida o línea vacía. 2. Elegir NO2 u ozono. 3. Leer con `readCsv` y el conversor correspondiente. | Solo salen los episodios de las líneas válidas, en orden, con sus fechas y escenario. No se comprueba el registro de errores en el log. | Generada |
| TC-PRP-10 | 14.1, 14.3, 14.4, 14.5, 14.6, 14.7, 14.8, 14.9, 14.12 | propiedad | `services/EnergyConsumptionPropertyTest#roundTrip` (P10, tarea 11.6) | 100 iteraciones | 1. Generar periodo 2020 a 2030, edificio 1 a 999999, siete textos de hasta 15 caracteres (vacíos, con tildes, `,`, `;`, comillas y saltos de línea), códigos 1 a 99, cuatro coordenadas y el consumo con `Double` entre -1000000 y 10000000, todos anulables al 20 %, enums de tipo, clase y unidad anulables al 10 %, y un booleano de BOM. 2. Escribir los 20 campos con `CSVWriter` de opencsv (`;`, LF), con o sin BOM. 3. Leer con `readCsv` (UTF-8) y `toEnergyConsumption`. | Un único `EnergyConsumption` igual al esperado en los 20 campos, con negativos, vacíos como `null` y textos conservados tal cual. | Generada |
| TC-PRP-11 | 14.11 | propiedad | `services/EnergyConsumptionPropertyTest#unknownCodedValueKeepsRow` (P12, tarea 11.9) | 100 iteraciones | 1. Generar una fila válida de 20 campos. 2. Sustituir una de las columnas 15 (tipo), 16 (clase) o 18 (unidad) por `?` más hasta 8 caracteres alfanuméricos. 3. Llamar a `toEnergyConsumption`. | La fila se conserva, el campo sustituido queda `null` y el resto no cambia. No se comprueba la advertencia en el log. | Generada |
| TC-PRP-12 | 14.13 | propiedad | `services/EnergyConsumptionPropertyTest#invalidRowsSkipped` (P13, tarea 11.8) | 100 iteraciones | 1. Generar de 0 a 15 filas, válidas o inválidas. Las inválidas tienen de 1 a 19 campos, o año, mes o edificio entre vacío, `abc`, `1.5`, `x1`, `#N/D` y `1e3`. 2. Llamar a `toEnergyConsumption` con cada fila. | Solo producen elementos las filas válidas (número y contenido iguales). No se comprueba el registro de errores en el log. | Generada |
| TC-PRP-13 | 14.10 | propiedad | `enums/EnergyEnumPropertyTest#caseInsensitive` (P11, tarea 11.7) | 100 iteraciones | 1. Generar de 1 a 20 booleanos de mayúscula o minúscula. 2. Aplicarlos cíclicamente a cada carácter del código de cada constante de `SensorType`, `EnergyClass` y `EnergyUnit`. 3. Llamar a `getByCode`. | Cada llamada devuelve la constante original. | Generada |
| TC-PRP-14 | 14.10 | propiedad | `enums/EnergyEnumPropertyTest#unknownCodesRejected` (sin número en el diseño) | 100 iteraciones | 1. Generar un texto cualquiera y anteponer `x-`. 2. Llamar a `getByCode` de los tres enums. | Los tres lanzan `IllegalArgumentException`. | Generada |
| TC-PRP-15 | 17.1, 17.2, 17.3, 17.4, 17.8 | propiedad | `helpers/CsvReaderPropertyTest#matchesOpencsv` (P14, tarea 9.10) | 100 iteraciones. `opencsv` con ámbito `test`. | 1. Generar de 1 a 6 registros de 1 a 5 campos de hasta 8 caracteres con tabulador, `;`, `,`, comillas, CR, LF y tildes. 2. Elegir comillas en todos los campos o no, separador `;` o `,` y terminador LF o CRLF. 3. Escribir con `CSVWriter` y leer con `CsvReader`. | Cada registro leído es igual al escrito y después `readNext()` devuelve `null`. Se descartan los registros con un único campo vacío cuando no se fuerzan las comillas, porque opencsv los escribe como línea vacía. | Generada |
| TC-PRP-16 | 19.1, 19.2, 19.3, 19.4, 19.5, 19.6 | propiedad | `helpers/JsonParserPropertyTest#roundTrip` (P15, tarea 9.11) | 100 iteraciones | 1. Generar un árbol de profundidad 0 a 3 con cadenas de hasta 10 caracteres de U+0000 a U+02FF, números `BigDecimal`, booleanos, `null`, listas y objetos de hasta 4 elementos. 2. Escribirlo escapando comillas, barra invertida, salto de línea y caracteres de control como `\uXXXX`, con espacios en blanco aleatorios. 3. Analizar con `JsonParser.parse`. | El árbol analizado es igual al generado. | Generada |
| TC-PRP-17 | 19.1, 19.2, 19.3, 19.4 | propiedad | `services/CkanResolverPropertyTest#picksFirstMatchingFormat` (P16, tarea 9.11) | 100 iteraciones. `HttpServer` local en `ckanPackageShowUrl`. | 1. Generar de 1 a 8 recursos con formato entre `CSV`, `csv`, `Csv`, `XML`, `xml`, `Xml`, `API`, `PDF` y `JSON`, y una URL `http://example.org/<alfanumérico>`. 2. Pedir `CSV`, `XML`, `csv` o `xml`. 3. Descartar las combinaciones sin recurso coincidente. 4. Llamar dos veces a `resolveResourceUrl`. | Las dos llamadas devuelven la URL del primer recurso con ese formato (sin distinguir mayúsculas) y el servidor recibe una sola petición. | Servidor local |
| TC-PRP-18 | 19.5, 19.6 | propiedad | `services/CkanResolverPropertyTest#invalidResponseThrows` (P17, tarea 9.11) | 100 iteraciones. `HttpServer` local. | 1. Generar un tipo de respuesta: estado HTTP de 400 a 599, JSON truncado, `success=false` o solo recursos `PDF` y `API`. 2. Llamar a `resolveResourceUrl("dataset", "CSV")`. | Se lanza `OpenDataServiceException`. | Servidor local |
| TC-PRP-19 | 20.1, 20.2, 20.4 | propiedad | `services/PagingPropertyTest#pagesEqualSingleResponse` (P18, tarea 9.12) | 100 iteraciones. `HttpServer` local. | 1. Generar de 2 a 25 registros de 56 campos alfanuméricos de 1 a 8 caracteres, para CSV y para XML, y un tamaño de página de 1 a n. 2. Servir una respuesta única sin cabeceras y la misma respuesta paginada con `page`, `pageRecords` y `totalRecords`. 3. Leer con `downloadCsvData` y `downloadXmlRecords`. | La lectura paginada es igual a la de la respuesta única y a los registros generados, en CSV y XML. | Servidor local |
| TC-PRP-20 | 20.3 | propiedad | `services/PagingPropertyTest#incompleteThrows` (P18, tarea 9.12) | 100 iteraciones. `HttpServer` local. | 1. Generar los datos como en TC-PRP-19 y un desfase de `totalRecords` entre -(n-1) y 5, distinto de 0. 2. Descartar los totales menores que caen justo al final de una página. 3. Leer CSV y XML paginados. | Ambas lecturas lanzan `OpenDataServiceException`. No cubre el límite de 1000 páginas (caso TC-OFF-51). | Servidor local |

## 3. Casos con red (live)

Necesitan red y dependen del estado del portal. Se ejecutan con `TC-MVN-07`.

| ID | Requisitos | Tipo | Clase y método | Precondiciones | Pasos | Resultado esperado | Fixture |
|---|---|---|---|---|---|---|---|
| TC-LIV-01 | 6.1, 6.3, 6.4, 12.9 | live | `services/MadridAirQualityDataServiceTest#testRealTimeCsvData` | Red | 1. Llamar a `readRealTimeCsvData()`. | Lista no vacía. Cada `Measure` tiene fecha, valor, magnitud, estado y estación. | Portal (conjunto 212531) |
| TC-LIV-02 | 6.2, 6.3, 6.5 | live | `services/MadridAirQualityDataServiceTest#testRealTimeXmlData` | Red | 1. Llamar a `readRealTimeXmlData()`. | Lista no vacía. Cada `Measure` tiene fecha, valor, magnitud, estado y estación. | Portal (conjunto 212531) |
| TC-LIV-03 | 9.1, 9.3, 20.6 | live | `services/MadridAirQualityDataServiceTest#testReadAccumulatedCsvData` | Red | 1. Llamar a `readAccumulatedCsvData`. | Lista no vacía de `Measure`. | Portal (conjunto 300755) |
| TC-LIV-04 | 9.2, 9.3, 20.6 | live | `services/MadridAirQualityDataServiceTest#testReadAccumulatedXmlData` | Red | 1. Llamar a `readAccumulatedXmlData`. | Lista no vacía de `Measure`. | Portal (conjunto 300755) |
| TC-LIV-05 | 4.1 | live | `services/MadridAirQualityDataServiceTest#testReadHistoricalData` | Red | 1. Llamar a `readHistoricalData(2022)`. | Lista no vacía. El método sigue funcionando sin cambios. | Portal |
| TC-LIV-06 | 8.1, 8.3 | live | `services/MadridWeatherDataServiceTest#testReadRealTimeCsvData` | Red | 1. Llamar a `readRealTimeCsvData`. | Lista no vacía de `Measure`. | Portal (conjunto 300392) |
| TC-LIV-07 | 8.2, 8.3 | live | `services/MadridWeatherDataServiceTest#testReadRealTimeXmlData` | Red | 1. Llamar a `readRealTimeXmlData`. | Lista no vacía de `Measure`. | Portal (conjunto 300392) |
| TC-LIV-08 | 7.1, 7.3, 20.6 | live | `services/MadridWeatherDataServiceTest#testReadAccumulatedCsvData` | Red | 1. Llamar a `readAccumulatedCsvData`. | Lista no vacía de `Measure`. | Portal (conjunto 300754) |
| TC-LIV-09 | 7.2, 7.3, 20.6 | live | `services/MadridWeatherDataServiceTest#testReadAccumulatedXmlData` | Red | 1. Llamar a `readAccumulatedXmlData`. | Lista no vacía de `Measure`. | Portal (conjunto 300754) |
| TC-LIV-10 | 4.1 | live | `services/MadridWeatherDataServiceTest#testReadHistoricalHourlyData` | Red | 1. Llamar al método histórico horario. | El método sigue funcionando sin cambios. | Portal |
| TC-LIV-11 | 4.1 | live | `services/MadridWeatherDataServiceTest#testReadHistoricalDailyData` | Red | 1. Llamar al método histórico diario. | El método sigue funcionando sin cambios. | Portal |
| TC-LIV-12 | 4.1 | live | `services/MadridAirQualityStationServiceTest#testReadStationCsvData` | Red | 1. Leer las estaciones de calidad del aire. | El método sigue funcionando sin cambios. | Portal |
| TC-LIV-13 | 4.1 | live | `services/MadridWeatherStationServiceTest#testReadStationCsvData` | Red | 1. Leer las estaciones meteorológicas. | El método sigue funcionando sin cambios. | Portal |
| TC-LIV-14 | 10.1, 10.3 | live | `services/MadridAirQualityEpisodeServiceLiveTest#testReadNo2Episodes` | Red | 1. Llamar a `readNo2Episodes()`. | Episodios de NO2 devueltos desde la URL resuelta del conjunto 300403. | Portal (conjunto 300403) |
| TC-LIV-15 | 11.1, 11.3 | live | `services/MadridAirQualityEpisodeServiceLiveTest#testReadOzoneEpisodes` | Red | 1. Llamar a `readOzoneEpisodes()`. | Episodios de ozono devueltos desde la URL resuelta del conjunto 300402. | Portal (conjunto 300402) |
| TC-LIV-16 | 14.1, 14.2 | live | `services/MadridBuildingEnergyDataServiceTest#testReadMonthlyDataLive` | Red | 1. Llamar a `readMonthlyData()`. 2. Revisar cada elemento. | Lista no vacía. Cada elemento tiene `period`, `buildingId` y `sensor`. | Portal (conjunto 300430) |
| TC-LIV-17 | 19.1, 19.2, 19.7, 20.6 | live | `services/OpenDataServiceResolverTest#liveResolvedUrlsAnswerOkAndAccumulatedDatasetsReturnAllRecords` | Red | 1. Resolver CSV (y XML cuando exista) de los seis conjuntos. 2. Pedir cada URL. 3. Leer los conjuntos acumulados. | Cada URL responde 200. Los acumulados devuelven todos los registros (suma igual a `totalRecords`) y al menos la primera página. | Portal (seis conjuntos) |
| TC-LIV-18 | 20.1, 20.2, 20.6 | live | `services/OpenDataServicePagingTest#liveAccumulatedAirQualityReadsAllRecords` | Red | 1. Pedir la primera página y leer `totalRecords`. 2. Leer `readAccumulatedCsvData`. | La respuesta es 200, existe la cabecera `totalRecords` y el número de filas leídas coincide con ella. | Portal (conjunto 300755) |

## 4. Matriz de trazabilidad: requisito a casos

Estados: **Cubierto** (hay un caso que valida el criterio), **Parcial** (el caso valida una parte, se indica cuál) y **No cubierto** (no hay caso). En los criterios sin prueba JUnit se indica el comando de los casos `TC-MVN` o `TC-CMD`.

| Requisito | Criterio | Casos | Estado y observaciones |
|---|---|---|---|
| 1 | 1.1, 1.2, 1.3, 1.4 | TC-POM-01 | Cubierto (inspección) |
| 1 | 1.5 | TC-POM-01, TC-MVN-03 | Cubierto |
| 2 | 2.1, 2.2 | TC-POM-01 | Cubierto (inspección) |
| 3 | 3.1 | TC-MVN-01 | Cubierto |
| 3 | 3.2 | TC-MVN-02 | Cubierto |
| 3 | 3.3 | TC-MVN-03, TC-MVN-04 | Cubierto |
| 3 | 3.4, 3.5 | TC-POM-01, TC-MVN-01 | Cubierto |
| 4 | 4.1 | TC-OFF-01, TC-OFF-02, TC-CMD-03, TC-LIV-05, TC-LIV-10 a TC-LIV-13 | Parcial: no hay una prueba que compare las firmas públicas con las anteriores. Se comprueban el comportamiento y la eliminación de las clases retiradas. |
| 4 | 4.2, 4.3 | TC-MVN-01, TC-MVN-02 | Cubierto (el build y las pruebas pasan con las versiones del POM) |
| 5 | 5.1, 5.2 | TC-CMD-07 | Cubierto (inspección del informe) |
| 5 | 5.3 | TC-CMD-05 | Cubierto |
| 5 | 5.4 | TC-CMD-06 | Cubierto (inspección) |
| 6 | 6.1 | TC-OFF-03, TC-LIV-01 | Cubierto |
| 6 | 6.2 | TC-OFF-05, TC-LIV-02 | Cubierto |
| 6 | 6.3 | TC-CMD-04, TC-LIV-01, TC-LIV-02, TC-LIV-17 | Cubierto |
| 6 | 6.4 | TC-CMD-02, TC-OFF-55 | Cubierto (comando y prueba) |
| 6 | 6.5 | TC-OFF-05, TC-OFF-07, TC-PRP-01 | Cubierto |
| 6 | 6.6 | TC-OFF-52, TC-CMD-03 | Cubierto (reflexión sobre las clases de servicio y comando) |
| 6 | 6.7 | TC-OFF-01, TC-OFF-08 | Parcial: `horario.csv` no se usa en ninguna prueba JUnit. El CSV se cubre con la línea construida de TC-OFF-02. |
| 6 | 6.8 | TC-PRP-06, TC-OFF-42 a TC-OFF-45 | Parcial: `downloadCsvData` y `downloadXmlRecords` lanzan `OpenDataServiceException` con cualquier estado de 400 a 599, y el resolver lanza en sus errores. Ninguna prueba llama a `MadridAirQualityDataService` con un fallo, ni comprueba la conversión de un XML mal formado en `OpenDataServiceException`. |
| 7 | 7.1 | TC-OFF-09, TC-LIV-08 | Cubierto |
| 7 | 7.2 | TC-OFF-10, TC-LIV-09 | Cubierto |
| 7 | 7.3 | TC-CMD-04, TC-LIV-08, TC-LIV-09, TC-LIV-17 | Cubierto |
| 7 | 7.4 | TC-CMD-02, TC-OFF-55 | Cubierto (comando y prueba) |
| 7 | 7.5 | TC-OFF-10, TC-OFF-11, TC-PRP-01 | Cubierto |
| 7 | 7.6 | TC-OFF-52, TC-CMD-03 | Cubierto (reflexión sobre las clases de servicio y comando) |
| 7 | 7.7 | TC-OFF-12, TC-OFF-01 | Parcial: igual que 6.7 |
| 7 | 7.8 | TC-PRP-06, TC-OFF-42 a TC-OFF-45 | Parcial: igual que 6.8, para `MadridWeatherDataService` |
| 8 | 8.1 | TC-OFF-09, TC-LIV-06 | Cubierto |
| 8 | 8.2 | TC-OFF-10, TC-LIV-07 | Cubierto |
| 8 | 8.3 | TC-CMD-04, TC-LIV-06, TC-LIV-07, TC-LIV-17 | Cubierto |
| 8 | 8.4 | TC-OFF-09, TC-OFF-10, TC-OFF-11 | Cubierto (la fixture usa el diseño común) |
| 8 | 8.5 | TC-PRP-06 | Parcial: igual que 6.8, para los datos del conjunto 300392 |
| 9 | 9.1 | TC-OFF-04, TC-LIV-03 | Cubierto |
| 9 | 9.2 | TC-OFF-06, TC-LIV-04 | Cubierto |
| 9 | 9.3 | TC-CMD-04, TC-LIV-03, TC-LIV-04, TC-LIV-17 | Cubierto |
| 9 | 9.4 | TC-OFF-04, TC-OFF-06 | Cubierto |
| 9 | 9.5 | TC-PRP-06 | Parcial: igual que 6.8, para los datos del conjunto 300755 |
| 10 | 10.1 | TC-OFF-13, TC-PRP-07, TC-LIV-14 | Cubierto |
| 10 | 10.2 | TC-OFF-13, TC-PRP-07 | Cubierto (tildes en ISO-8859-1, cabecera omitida) |
| 10 | 10.3 | TC-OFF-38, TC-CMD-04, TC-LIV-14, TC-LIV-17 | Cubierto |
| 10 | 10.4, 10.5 | TC-OFF-13, TC-PRP-07 | Cubierto |
| 10 | 10.6 | TC-OFF-13, TC-PRP-07 | Cubierto (horas de uno y dos dígitos con formato `H:mm`, zona `Europe/Madrid`) |
| 10 | 10.7 | TC-OFF-13, TC-PRP-07 | Cubierto |
| 10 | 10.8 | TC-OFF-15, TC-PRP-09 | Parcial: se comprueba que las líneas inválidas se omiten sin afectar a las válidas, pero no el registro en el log. |
| 10 | 10.9 | TC-PRP-06 | Parcial: igual que 6.8, para `readNo2Episodes` |
| 11 | 11.1 | TC-OFF-14, TC-PRP-08, TC-LIV-15 | Cubierto |
| 11 | 11.2 | TC-OFF-14, TC-PRP-08 | Cubierto |
| 11 | 11.3 | TC-CMD-04, TC-LIV-15, TC-LIV-17 | Cubierto |
| 11 | 11.4 | TC-OFF-14, TC-PRP-08 | Cubierto |
| 11 | 11.5 | TC-OFF-15, TC-PRP-08 | Cubierto |
| 11 | 11.6, 11.7 | TC-OFF-14, TC-PRP-08 | Cubierto |
| 11 | 11.8 | TC-OFF-15, TC-PRP-09 | Parcial: igual que 10.8 |
| 11 | 11.9 | TC-PRP-06 | Parcial: igual que 6.8, para `readOzoneEpisodes` |
| 12 | 12.1, 12.2 | TC-OFF-01, TC-OFF-02, TC-OFF-03 a TC-OFF-06, TC-OFF-09, TC-OFF-10, TC-PRP-03 | Cubierto |
| 12 | 12.3 | TC-OFF-01, TC-OFF-02, TC-PRP-02 | Cubierto (primera hora 01:00, última 00:00 del día siguiente) |
| 12 | 12.4 | TC-OFF-01, TC-OFF-02, TC-PRP-02 | Cubierto (con cinco zonas horarias por defecto distintas) |
| 12 | 12.5 | TC-OFF-53 | Parcial: la prueba solo comprueba el código 431. No comprueba que el catálogo contenga todos los códigos de calidad del aire de la documentación. |
| 12 | 12.6 | TC-OFF-53 | Cubierto (80 a 83 y 86 a 89) |
| 12 | 12.7 | TC-OFF-54 | Cubierto |
| 12 | 12.8 | TC-OFF-09, TC-OFF-10, TC-OFF-31, TC-PRP-04 | Cubierto |
| 12 | 12.9 | TC-OFF-03, TC-OFF-09, TC-OFF-27, TC-PRP-05 | Cubierto |
| 12 | 12.10 | TC-OFF-02, TC-OFF-03, TC-OFF-05, TC-OFF-09, TC-OFF-10, TC-PRP-02 | Cubierto |
| 13 | 13.1 | TC-OFF-13, TC-OFF-14 | Cubierto |
| 13 | 13.2 | TC-OFF-04, TC-OFF-06 | Cubierto |
| 13 | 13.3 | TC-OFF-09, TC-OFF-10 | Cubierto |
| 13 | 13.4 | TC-OFF-03 a TC-OFF-06, TC-OFF-09, TC-OFF-10 | Cubierto |
| 13 | 13.5 | TC-MVN-02 | Cubierto |
| 14 | 14.1 | TC-OFF-16, TC-PRP-10, TC-LIV-16 | Cubierto |
| 14 | 14.2 | TC-OFF-38, TC-CMD-04, TC-LIV-16, TC-LIV-17 | Cubierto |
| 14 | 14.3 | TC-OFF-16, TC-OFF-27, TC-PRP-10 | Cubierto |
| 14 | 14.4 | TC-OFF-17, TC-OFF-19, TC-OFF-20, TC-OFF-21, TC-PRP-10 | Cubierto (TC-PRP-10 comprueba los 20 campos) |
| 14 | 14.5 | TC-OFF-20, TC-OFF-25, TC-PRP-10 | Cubierto |
| 14 | 14.6 | TC-OFF-17, TC-OFF-19, TC-PRP-10 | Cubierto |
| 14 | 14.7 | TC-OFF-17, TC-PRP-10 | Cubierto |
| 14 | 14.8 | TC-OFF-18, TC-PRP-10 | Cubierto |
| 14 | 14.9 | TC-OFF-21, TC-PRP-10 | Cubierto |
| 14 | 14.10 | TC-OFF-17, TC-OFF-19, TC-PRP-13 | Cubierto |
| 14 | 14.11 | TC-OFF-22, TC-PRP-11 | Parcial: se comprueba que la fila se conserva con el campo vacío, pero no la advertencia en el log. |
| 14 | 14.12 | TC-OFF-21, TC-PRP-10 | Cubierto (`#N/D` y textos arbitrarios conservados). `Centros Mixtos` no está en la fixture. |
| 14 | 14.13 | TC-OFF-16, TC-PRP-12 | Parcial: se comprueba la omisión de filas con menos de 20 campos y con año, mes o edificio no enteros, pero no el registro del error en el log. |
| 14 | 14.14 | TC-PRP-06, TC-LIV-16 | Parcial: igual que 6.8, para `readMonthlyData`. TC-LIV-16 solo prueba el caso correcto. |
| 15 | 15.1 | TC-OFF-16 | Cubierto |
| 15 | 15.2 | TC-OFF-17 a TC-OFF-22 | Cubierto |
| 15 | 15.3 | TC-MVN-02 | Cubierto |
| 16 | 16.1, 16.2, 16.3 | TC-MVN-05, TC-POM-01 | Cubierto |
| 16 | 16.4 | TC-MVN-04, TC-MVN-06 | Cubierto |
| 16 | 16.5 | TC-MVN-04 | Cubierto |
| 16 | 16.6 | TC-CMD-01 | Cubierto (comando) |
| 17 | 17.1 | TC-OFF-23, TC-OFF-24, TC-PRP-15 | Cubierto |
| 17 | 17.2, 17.3 | TC-OFF-25, TC-OFF-46, TC-PRP-15 | Cubierto |
| 17 | 17.4 | TC-OFF-23, TC-PRP-15 | Cubierto |
| 17 | 17.5 | TC-OFF-27, TC-PRP-05 | Cubierto |
| 17 | 17.6 | TC-OFF-28, TC-OFF-56 | Cubierto |
| 17 | 17.7 | TC-OFF-29, TC-OFF-57 | Cubierto |
| 17 | 17.8 | TC-OFF-26, TC-PRP-15 | Cubierto (con separador `;` o `,` y comilla estándar). TC-PRP-15 descarta el registro de un único campo vacío sin comillas forzadas, que `opencsv` escribe como línea vacía. |
| 17 | 17.9 | Ninguno | No cubierto: ninguna prueba comprueba que la lectura sea registro a registro. |
| 18 | 18.1 | TC-OFF-05, TC-OFF-06, TC-OFF-08, TC-OFF-30, TC-OFF-31, TC-PRP-01 | Cubierto |
| 18 | 18.2 | TC-OFF-10, TC-OFF-31 | Cubierto (TC-PRP-01 siempre genera los 56 campos) |
| 18 | 18.3 | TC-OFF-30, TC-OFF-31, TC-PRP-01 | Parcial: se prueban el formato actual (mayúsculas, sin espacio de nombres) y el antiguo (con espacio de nombres). No hay casos con mayúsculas mezcladas. |
| 18 | 18.4 | TC-OFF-31, TC-PRP-01 | Cubierto (elemento `other` fuera de `record` y elementos extra dentro) |
| 18 | 18.5 | Ninguno | No cubierto: ninguna fixture ni prueba contiene `Dato_Diario`. |
| 18 | 18.6 | TC-OFF-59 | Cubierto (una entidad externa de un `DOCTYPE` no se resuelve) |
| 18 | 18.7 | TC-OFF-32, TC-OFF-58 | Parcial: se comprueba la excepción del lector, no su conversión en `OpenDataServiceException` en los servicios. |
| 18 | 18.8 | Ninguno | No cubierto |
| 19 | 19.1 | TC-OFF-36, TC-PRP-17, TC-LIV-17 | Cubierto |
| 19 | 19.2 | TC-OFF-36 a TC-OFF-40, TC-PRP-17 | Cubierto |
| 19 | 19.3 | TC-OFF-38, TC-OFF-39, TC-PRP-17 | Cubierto (el CSV se elige entre recursos de otros formatos en cualquier posición) |
| 19 | 19.4 | TC-OFF-41, TC-PRP-17 | Cubierto |
| 19 | 19.5 | TC-OFF-40, TC-OFF-42 a TC-OFF-45, TC-PRP-18 | Cubierto |
| 19 | 19.6 | TC-OFF-33, TC-OFF-34, TC-OFF-35, TC-PRP-16 | Cubierto |
| 19 | 19.7 | TC-OFF-36, TC-OFF-38, TC-LIV-17 | Cubierto |
| 19 | 19.8 | TC-OFF-36 a TC-OFF-45 | Cubierto (todas usan un servidor local) |
| 19 | 19.9 | TC-CMD-04 | Cubierto (comando) |
| 20 | 20.1 | TC-OFF-46, TC-OFF-47, TC-PRP-19, TC-LIV-18 | Cubierto |
| 20 | 20.2 | TC-OFF-46, TC-OFF-47, TC-PRP-19 | Cubierto |
| 20 | 20.3 | TC-OFF-49, TC-OFF-50, TC-OFF-51, TC-PRP-20 | Cubierto |
| 20 | 20.4 | TC-OFF-48, TC-PRP-19 | Cubierto |
| 20 | 20.5 | TC-OFF-46 | Cubierto (registro CSV con salto de línea) |
| 20 | 20.6 | TC-LIV-03, TC-LIV-04, TC-LIV-08, TC-LIV-09, TC-LIV-17, TC-LIV-18 | Cubierto |

## 5. Resultado de la comprobación de cobertura

Todos los requisitos del 1 al 20 tienen al menos un caso. Tras implementar la prueba de configuración y catálogos (tarea 8.5) y las pruebas de propiedades (tareas 9.1 a 9.12 y 11.6 a 11.9), quedan tres criterios sin caso y diecisiete con cobertura parcial. Este documento no inventa casos para ellos.

### Criterios no cubiertos

| Criterio | Requisito | Motivo |
|---|---|---|
| 17.9, 18.8 | Lectura registro a registro sin cargar todo en memoria | Ninguna prueba lo comprueba. |
| 18.5 | `XmlRecordReader` ignora `Dato_Diario` | Ninguna fixture ni prueba contiene `Dato_Diario`. |

### Criterios con cobertura parcial

| Criterio | Qué falta |
|---|---|
| 4.1 | No hay una prueba que compare las firmas públicas con las anteriores. |
| 6.7, 7.7 | `horario.csv` no se usa en ninguna prueba JUnit. |
| 6.8, 7.8, 8.5, 9.5, 10.9, 11.9, 14.14 | La propiedad TC-PRP-06 prueba `downloadCsvData` y `downloadXmlRecords` de `OpenDataService`, y el resolver y la paginación tienen sus propias pruebas de error. Ninguna prueba provoca el fallo a través de cada servicio de datos, ni comprueba que un XML mal formado se convierta en `OpenDataServiceException`. |
| 10.8, 11.8, 14.13 | Se comprueba que las líneas inválidas se omiten, pero no el registro del error en el log. |
| 12.5 | Solo se comprueba el código 431 de `Magnitude`, no el catálogo completo de calidad del aire. |
| 14.11 | Se comprueba que la fila se conserva con el campo vacío, pero no la advertencia en el log. |
| 18.3 | No hay casos con mayúsculas mezcladas en los nombres de elemento. |
| 18.7 | Se comprueba la excepción del lector, no su conversión en `OpenDataServiceException` en los servicios. |

Criterios que antes figuraban como no cubiertos o parciales y ahora están cubiertos: 6.6, 7.6, 10.6, 12.4, 12.6, 12.7, 12.8, 14.4, 17.8, 18.6 y 19.6.

## 6. Resumen de casos

Recuento hecho sobre los ficheros de `src/test/java`: 97 métodos `@Test` o `@Property` en 26 clases (59 offline, 18 live y 20 propiedades).

| Tipo | Casos | Identificadores |
|---|---|---|
| POM (inspección o búsqueda) | 7 | TC-POM-01, TC-CMD-01 a TC-CMD-04, TC-CMD-06, TC-CMD-07 |
| Maven (comando) | 8 | TC-MVN-01 a TC-MVN-07, TC-CMD-05 |
| Offline | 59 | TC-OFF-01 a TC-OFF-59 |
| Live | 18 | TC-LIV-01 a TC-LIV-18 |
| Propiedad | 20 | TC-PRP-01 a TC-PRP-20 |
