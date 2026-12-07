# Design Document

## Overview

Esta funcionalidad pone al día el módulo `opendata-madrid` en tres frentes: las versiones de dependencias y plugins del `pom.xml`, la reducción de dependencias para que la librería sea ligera dentro de otros proyectos, y la lectura de los datos abiertos de calidad del aire y meteorología, más los episodios de contaminación por NO2 y ozono y el consumo de energía en edificios municipales.

La comprobación de los recursos reales (6 de diciembre de 2026) cambia el alcance respecto a un simple cambio de versiones:

- `www.mambiente.madrid.es` no se resuelve (NXDOMAIN). Los servicios actuales fallan con ese host.
- Los datasets publican CSV, XML y JSON desde `datos.madrid.es`. Esas URLs responden con una redirección 302 a `ciudadesabiertas.madrid.es`. `HttpURLConnection` la sigue porque origen y destino usan HTTPS.
- El XML actual tiene raíz `Result`, elementos `record` y nombres en mayúsculas, sin espacio de nombres. No coincide con las clases JAXB `Datos` y `DatoHorario`, que corresponden al formato antiguo.
- Los CSV de calidad del aire y meteorología son UTF-8 con BOM. Los de episodios son ISO-8859-1.
- El CSV de ozono tiene 8 campos (añade `PROTOCOLO`) y la cabecera de la primera columna está corrupta (`16:08`).
- El CSV de consumo de energía (UTF-8 con BOM, unos 10 MB y 36.572 filas) tiene 90 filas con saltos de línea dentro de direcciones entrecomilladas. Mezcla mayúsculas y minúsculas en `TIPO`, `CLASE` y `UNIDADES`, y contiene `#N/D`, la unidad `0`, consumos vacíos (19) y negativos (55).

La librería arrastra hoy 19 jars en tiempo de ejecución (`mvn dependency:tree`): `opencsv` con 6 transitivos, `commons-io`, `slf4j-api`, JAXB con 4, Jackson con 5 y `jakarta.annotation-api`. En el código de `src/main` solo se usan `opencsv` (en `OpenDataService`), `commons-io` (`FilenameUtils.getExtension`), JAXB (`Datos`, `DatoHorario`, `DatoDiario` y `ObjectHelper`) y SLF4J. Jackson y `jakarta.annotation-api` solo los necesita el cliente OpenAPI opcional.

### Decisiones clave

| Decisión | Motivo | Alternativa descartada |
| --- | --- | --- |
| Subir cada dependencia y plugin a la última versión estable, con propiedades compartidas para Jackson y SLF4J | Cumple los requisitos 1 y 2 | Subir solo las vulnerables: deja versiones mezcladas |
| Dejar `slf4j-api` como única dependencia en ejecución | Es un solo jar y la fachada estándar de logging en librerías | `System.Logger`: obliga a reescribir el logging y rompe la convención del proyecto |
| Mover Jackson, `jackson-datatype-jsr310`, `jackson-databind-nullable` y `jakarta.annotation-api` al perfil `generate-openapi` | Ningún código de `src/main` las usa. Solo el cliente generado | Mantenerlas: 9 jars innecesarios para quien no genera el cliente |
| Sustituir `commons-io` por código del JDK | Solo se usaba `FilenameUtils.getExtension`. El BOM se quita en `CsvReader` | Mantenerla para `BOMInputStream`: un jar por una utilidad |
| Sustituir JAXB por un lector StAX (`XmlRecordReader`) que produce `String[]` con el orden del CSV | StAX es del JDK. Un único mapeo para CSV y XML. Lee en streaming los XML de 3 a 5 MB. Evita conflictos de JAXB en los proyectos consumidores | Mantener JAXB: 4 jars y problemas conocidos de runtime |
| Eliminar `Datos`, `DatoHorario`, `DatoDiario` y `ObjectHelper` | Sin JAXB no tienen parser y solo describen el formato antiguo. Rotura de API aceptada por el mantenedor | Dejarlos sin anotaciones: código muerto |
| Sustituir `opencsv` por `CsvReader`, un lector CSV propio de unas 40 líneas, y dejar `opencsv` solo en `test` | Quita 7 jars de las dependencias de los consumidores. Las pruebas de propiedades comparan `CsvReader` con `opencsv` como modelo de referencia | Mantener `opencsv`: arrastra `commons-beanutils` y `commons-collections` 3.2.2 |
| Eliminar `readRealTimeTxtData` de los dos servicios | El portal ya no publica TXT y el host antiguo no existe. Lo pidió el mantenedor | Dejarlo como `@Deprecated`: mantendría código muerto |
| JSON de mediciones fuera de alcance | La documentación oficial no lo describe | Parsear JSON de mediciones con Jackson |
| Resolver las URLs de descarga con `package_show` (API CKAN del OpenAPI) y un `JsonParser` propio de unas 100 líneas | Las URLs cambian de host y de ruta (`ciudadesabiertas.madrid.es`, `airedemadrid.madrid.es`, nombres de fichero nuevos). Resolver por dataset y formato evita romper la librería cuando cambian. Un parser propio mantiene `slf4j-api` como única dependencia | URLs fijas: ya fallaron con `mambiente.madrid.es`. Jackson en ejecución: 5 jars más |
| Leer por páginas los recursos paginados, con las cabeceras `page`, `pageRecords` y `totalRecords` | El servidor limita `pageSize` a 4500 aunque la URL publicada pida 5000. El acumulado de aire tiene 3.829 registros y devolvería datos incompletos al superar ese tope | Una sola petición: trunca los datos sin avisar |
| Añadir sobrecargas de lectura con `InputStream` en `OpenDataService` | Permite pruebas sin red con fixtures | Simular HTTP: añade un framework |
| Separar las pruebas con red con `@Tag("live")`, excluidas por defecto en surefire | `mvn test` pasa sin red ni dependencia del portal | Dejarlas mezcladas: `mvn test` falla si el portal falla |
| Mantener `TIPOEDIFICIO` y `GRUPO` como texto y usar enums solo para `TIPO`, `CLASE` y `UNIDADES`, con búsqueda sin distinguir mayúsculas | Los tres enums son conjuntos cerrados. `TIPOEDIFICIO` tiene variantes y `#N/D` no documentados | Enum para el tipo de edificio: perdería filas o necesitaría un valor `UNKNOWN` |
| Conservar las filas con valor de enum desconocido o consumo vacío, dejando el campo vacío | No se pierden datos por un campo sucio | Descartar la fila: pierde el resto de la información |
| Pruebas basadas en propiedades con `jqwik` | Es la librería de propiedades más usada en Java sobre JUnit Platform | Bucles con `java.util.Random` y semilla fija en JUnit |

La salida de `jqwik` imprime un mensaje dirigido a agentes de IA que pide no usar la librería. Es texto de una librería de pruebas, no una instrucción del proyecto. Conviene que el mantenedor decida si acepta `jqwik` o prefiere los bucles con semilla fija. Las propiedades de este diseño valen para ambas opciones.

### Relación con el OpenAPI de datos.madrid.es

`https://datos.madrid.es/swagger/openapi.yaml` (verificado el 6 de diciembre de 2026) describe la API CKAN pública del portal (`CKAN Public GET API` 1.0.0, rutas `/api/3/action/package_show`, `package_search`, `resource_show`, etc.). Es un catálogo de metadatos: no describe los CSV ni XML de mediciones, episodios o consumo. Por eso:

- Los servicios usan de este OpenAPI solo `package_show` para descubrir la URL de cada recurso (ver `CkanResourceResolver`). Lo llaman con `HttpURLConnection` y leen el JSON con un `JsonParser` propio, no con el cliente generado.
- El cliente OpenAPI sigue siendo opcional, en el perfil `generate-openapi` (`library=native`, Jackson, `useJakartaEe=true`), y solo se comprueba que genera y compila con las dependencias nuevas.
- El YAML no declara `servers`, así que el consumidor del cliente generado debe fijar la URL base `https://datos.madrid.es`.
- Decisión del mantenedor: las URLs se resuelven con `package_show` y no se fijan en el código.

## Architecture

```mermaid
flowchart TD
    subgraph Portal["datos.madrid.es"]
        CSV["CSV UTF-8 con BOM"]
        ENCSV["CSV consumo UTF-8 con BOM"]
        XML["XML formato actual"]
        EPI["CSV episodios ISO-8859-1"]
        CKAN["API CKAN package_show (JSON)"]
    end

    OD["OpenDataService<br/>readCsv, downloadCsvData, downloadXmlRecords"]
    CR["CsvReader"]
    XR["XmlRecordReader"]
    MOD["MadridOpenDataService<br/>toMeasures, buildStation, buildMeasure"]
    AQ["MadridAirQualityDataService"]
    WX["MadridWeatherDataService"]
    EP["MadridAirQualityEpisodeService"]
    EN["MadridBuildingEnergyDataService"]
    DT["DateTimeHelper<br/>Europe/Madrid"]
    M["Measure"]
    E["Episode"]
    C["EnergyConsumption"]

    CSV --> OD
    OD --> CR
    OD --> XR
    ENCSV --> OD
    XML --> OD
    EPI --> OD
    CKAN --> OD
    OD --> MOD
    MOD --> AQ
    MOD --> WX
    MOD --> EP
    MOD --> EN
    DT --> MOD
    AQ --> M
    WX --> M
    EP --> E
    EN --> C
```

Flujo de lectura de mediciones (CSV y XML):

```mermaid
sequenceDiagram
    participant C as Cliente
    participant S as DataService
    participant O as OpenDataService
    participant M as MadridOpenDataService
    C->>S: readRealTimeCsvData o readRealTimeXmlData
    S->>O: downloadCsvData con url, UTF-8, separador y cabecera, o downloadXmlRecords con url
    O-->>S: lista de String array
    S->>M: toMeasures con cada String array, igual para CSV y XML
    M-->>S: lista de Measure
    S-->>C: lista de Measure
```

## Components and Interfaces

### pom.xml

Versiones a fecha 6 de diciembre de 2026, según Maven Central (solo versiones estables):

| Artefacto | Actual | Nueva | Nota |
| --- | --- | --- | --- |
| `org.projectlombok:lombok` | 1.18.38 | 1.18.48 | Propiedad `lombok.version` |
| `com.opencsv:opencsv` | 5.12.0 | 5.12.0 | Pasa a ámbito `test` (modelo de referencia y escritura en pruebas) |
| `commons-io:commons-io` | 2.21.0 | 2.22.0 | Se actualiza primero y se elimina al final (tarea 5.3) |
| `org.slf4j:slf4j-api` | 1.7.36 | 2.0.20 | Propiedad `org.slf4j.version` |
| `org.slf4j:slf4j-simple` (test) | 1.7.36 fijo | 2.0.20 | Pasa a usar `org.slf4j.version` |
| `jakarta.xml.bind:jakarta.xml.bind-api` | 3.0.1 | 4.0.5 | Se actualiza primero y se elimina al final (tarea 5.3) |
| `com.sun.xml.bind:jaxb-impl` (runtime) | 3.0.2 | 4.0.9 | Igual: se elimina al final |
| `com.fasterxml.jackson.core:jackson-databind` | 2.21.0 | 2.23.0 | Propiedad `jackson.version`. Pasa al perfil `generate-openapi` |
| `com.fasterxml.jackson.datatype:jackson-datatype-jsr310` | 2.17.1 | 2.23.0 | Usa `jackson.version` |
| `jakarta.annotation:jakarta.annotation-api` | 2.1.1 | 3.0.0 | Pasa al perfil `generate-openapi`. Si falla, se mantiene 2.1.1 (requisito 4.3) |
| `org.openapitools:jackson-databind-nullable` | 0.2.6 | 0.2.13 | Pasa al perfil `generate-openapi` |
| `org.junit.jupiter:junit-jupiter` (test) | 6.0.3 | 6.1.3 | Propiedad `org.junit.jupiter.version` |
| `org.apache.maven.plugins:maven-compiler-plugin` | 3.15.0 | 3.16.0 | La 4.0.0-beta-5 no es estable |
| `org.openapitools:openapi-generator-maven-plugin` | 7.19.0 | 7.28.0 | Perfil `generate-openapi` |
| `org.apache.maven.plugins:maven-surefire-plugin` | sin declarar | 3.6.1 | Nuevo, para `excludedGroups` |
| `net.jqwik:jqwik` (test) | no existe | 1.10.2 | Nuevo, propiedad `jqwik.version` |

El orden de trabajo es: primero subir todas las versiones (los jars aún se usan), después adaptar el código y, al final, quitar las dependencias que ya no se usan. Así cada paso compila.

Dependencias resultantes:

| Ámbito | Artefactos |
| --- | --- |
| `compile` | `slf4j-api` |
| `provided` | `lombok` |
| `test` | `junit-jupiter`, `jqwik`, `opencsv`, `slf4j-simple` |
| Perfil `generate-openapi` | `jackson-databind`, `jackson-datatype-jsr310` (ambas con `jackson.version`), `jackson-databind-nullable`, `jakarta.annotation-api` |

Al final, `mvn dependency:tree -Dscope=runtime` debe mostrar solo `slf4j-api`.

Surefire:

```xml
<plugin>
  <artifactId>maven-surefire-plugin</artifactId>
  <version>3.6.1</version>
  <configuration><excludedGroups>live</excludedGroups></configuration>
</plugin>
```

Las pruebas con red se ejecutan con `mvn test -DexcludedGroups=none -Dgroups=live`.

### OpenDataService

Cambios (todos `protected`, mismo paquete que las pruebas):

```java
// Nueva: lectura de CSV desde cualquier InputStream, usada por downloadCsvData y por las pruebas.
protected List<E> readCsv(InputStream in, Charset charset, char separator,
        boolean skipHeader, Transform<E> transform) throws IOException;

// Existente: delega en la siguiente con UTF-8.
protected List<E> downloadCsvData(String url, char separator, boolean skipHeader, Transform<E> transform)
        throws OpenDataServiceException;

// Nueva: igual con charset explícito.
protected List<E> downloadCsvData(String url, Charset charset, char separator,
        boolean skipHeader, Transform<E> transform) throws OpenDataServiceException;

// Nueva: lectura de XML con StAX. Sustituye a downloadXmlData(url, Class).
protected List<String[]> downloadXmlRecords(String url) throws OpenDataServiceException;
protected List<String[]> readXmlRecords(InputStream in) throws IOException, XMLStreamException;
```

- `readCsv` usa `CsvReader` con un `InputStreamReader` del `Charset` indicado. `CsvReader` ignora el BOM.
- En `downloadZipData`, `FilenameUtils.getExtension(...).equals("csv")` pasa a `entry.getName().toLowerCase(Locale.ROOT).endsWith(".csv")`, y `processCsvFile` usa `CsvReader`.
- Si la respuesta HTTP no es 200, `downloadCsvData` y `downloadXmlRecords` lanzan `OpenDataServiceException` con el código recibido. Hoy devuelven una lista vacía o `null` sin avisar (requisitos 6.8, 7.8, 8.5, 9.5, 10.9 y 11.9).
- `downloadZipData` no cambia.
- `HttpURLConnection` sigue desconectándose en `finally`.

### MadridOpenDataService

- `buildMeasure(...)`: el estado pasa de `MeasureStatus.valueOf(valid)` a `"V".equals(valid) ? MeasureStatus.V : MeasureStatus.N`. Hoy un código distinto de `V` o `N` lanza `IllegalArgumentException` y se pierde el registro entero (requisitos 12.1 y 12.2).
- `toMeasures(List<String[]> lines)`: nuevo, llama a `toMeasures(String[])` para cada registro leído con `XmlRecordReader`. Se elimina `toMeasures(DatoHorario)`.
- `toMeasures(String[] line)`: sin cambios de mapeo. Toma estación y magnitud de los campos 0 a 3 y no usa `PUNTO_MUESTREO` (requisito 12.8).

### DateTimeHelper

Las tres sobrecargas de `toZonedDateTime` pasan de `ZoneId.systemDefault()` a la constante `MADRID = ZoneId.of("Europe/Madrid")` (requisito 12.4). Se añade:

```java
public static ZonedDateTime toZonedDateTime(String date, String time); // "dd/MM/yyyy" + "H:mm"
```

Limitación conocida: el cálculo de la hora `HNN` suma `NN` horas transcurridas a las 00:00 de Madrid. En los dos días de cambio de hora del año (23 y 25 horas) esto no refleja exactamente la regla de la documentación. Queda fuera de este alcance.

### Servicios de calidad del aire y meteorología

Las URLs no se fijan en el código. Cada método llama a `resolveResourceUrl(datasetId, formato)` (ver `CkanResourceResolver`), que consulta `https://datos.madrid.es/api/3/action/package_show?id=<datasetId>` y elige el recurso por formato. El orden y el identificador de los recursos cambian entre datasets, por lo que no se usan.

| Servicio y método | Dataset (`id` de `package_show`) | Formato | URL publicada el 6 de diciembre de 2026 (informativa) |
| --- | --- | --- | --- |
| `MadridAirQualityDataService.readRealTimeCsvData` | `212531-0-calidad-aire-tiempo-real` | CSV | `https://ciudadesabiertas.madrid.es/dynamicAPI/API/query/calair_tiemporeal.csv?pageSize=5000` |
| `MadridAirQualityDataService.readRealTimeXmlData` | `212531-0-calidad-aire-tiempo-real` | XML | `.../calair_tiemporeal.xml?pageSize=5000` |
| `MadridAirQualityDataService.readAccumulatedCsvData` (nuevo) | `300755-0-calidad-aire-tiempo-real-acumula` | CSV | `.../calair_tiemporeal_ult.csv?pageSize=5000` |
| `MadridAirQualityDataService.readAccumulatedXmlData` (nuevo) | `300755-0-calidad-aire-tiempo-real-acumula` | XML | `.../calair_tiemporeal_ult.xml?pageSize=5000` |
| `MadridWeatherDataService.readRealTimeCsvData` | `300392-0-meteorologia-tiempo-real` | CSV | `.../meteo_tiemporeal.csv?pageSize=5000` |
| `MadridWeatherDataService.readRealTimeXmlData` | `300392-0-meteorologia-tiempo-real` | XML | `.../meteo_tiemporeal.xml?pageSize=5000` |
| `MadridWeatherDataService.readAccumulatedCsvData` (nuevo) | `300754-0-meteorologia-tiempo-real-acumula` | CSV | `.../meteo_tiemporeal_ult.csv?pageSize=5000` |
| `MadridWeatherDataService.readAccumulatedXmlData` (nuevo) | `300754-0-meteorologia-tiempo-real-acumula` | XML | `.../meteo_tiemporeal_ult.xml?pageSize=5000` |

Verificado el 7 de diciembre de 2026: el servidor pagina estos recursos y limita `pageSize` a 4500 (pedir 5000 devuelve 4500). El acumulado de aire tiene hoy 3.829 registros y el de meteorología en tiempo real 81. Por eso `OpenDataService` lee por páginas (ver «Lectura por páginas»).
- Los métodos XML (`readRealTimeXmlData` y `readAccumulatedXmlData`) leen los registros con `downloadXmlRecords` y los convierten con `toMeasures(List<String[]>)`.
- Se eliminan los dos métodos `readRealTimeTxtData`, junto con el parseo de líneas TXT y las constantes `URL_BASE` del host antiguo. Los imports que dejen de usarse (`Arrays`, `Technique`, `Magnitude` si procede) se retiran. Es la única rotura de la API pública (requisito 4.1).
- Cada servicio declara como constantes `private static final String` el identificador del dataset (no la URL). `opendata.properties` solo guarda la URL de OpenAPI y no cambia. La URL base de `package_show` es una constante de `OpenDataService`, sustituible en pruebas.
- Los métodos históricos (`readHistoricalData`, `readHistoricalHourlyData`, `readHistoricalDailyData`) no cambian.

### Lectores propios (paquete `helpers`)

Sustituyen a `opencsv` y a JAXB. Solo usan clases del JDK.

```java
public final class CsvReader implements Closeable {
    public CsvReader(Reader reader, char separator);
    /** Siguiente registro, o null al final. Una línea vacía devuelve un registro con un campo vacío. */
    public String[] readNext() throws IOException;
}

public final class XmlRecordReader implements Closeable {
    public XmlRecordReader(InputStream in) throws XMLStreamException;
    /** Siguiente registro de 56 posiciones en orden CSV, o null al final. */
    public String[] readNext() throws XMLStreamException;
}
```

`CsvReader`:

- Lee carácter a carácter con un `BufferedReader`. Ignora un primer carácter U+FEFF.
- Fuera de comillas, el separador cierra el campo y CR, LF o CRLF cierran el registro.
- Un campo que empieza por `"` se lee hasta la comilla de cierre. Dentro, el separador y los saltos de línea forman parte del campo, y `""` produce una comilla. Tras la comilla de cierre, los caracteres hasta el siguiente separador se añaden al campo.
- Si el texto termina con comillas sin cerrar, lanza `IOException`.
- Una comilla en medio de un campo sin comillas se trata como carácter normal.

`XmlRecordReader`:

- Usa `XMLInputFactory` con `SUPPORT_DTD` y `IS_SUPPORTING_EXTERNAL_ENTITIES` en `false`, igual que el `ObjectHelper` actual.
- Recorre los eventos y, al encontrar un elemento `record` o `Dato_Horario` (sin distinguir mayúsculas ni espacio de nombres), recoge el texto de sus hijos por nombre en mayúsculas. Al cerrar el elemento devuelve el `String[56]` con `PROVINCIA`, `MUNICIPIO`, `ESTACION`, `MAGNITUD`, `PUNTO_MUESTREO`, `ANO`, `MES`, `DIA` y `H01`, `V01` a `H24`, `V24`, con cadena vacía si falta alguno.
- Ignora los elementos fuera de un registro (`page`, `status`, `first`, etc.) y los `Dato_Diario`.
- Procesa un registro cada vez, sin construir el documento. El XML acumulado de 4,6 MB se lee en streaming.

### Resolución de URLs con `package_show`

Clases nuevas del paquete `helpers`, solo con clases del JDK:

```java
public final class JsonParser {
    /** Devuelve Map (LinkedHashMap), List, String, BigDecimal, Boolean o null. Lanza IOException si el JSON está mal formado. */
    public static Object parse(Reader reader) throws IOException;
}
```

Método nuevo en `OpenDataService`:

```java
protected String ckanPackageShowUrl = "https://datos.madrid.es/api/3/action/package_show";

protected String resolveResourceUrl(String datasetId, String format) throws OpenDataServiceException;
```

- Llama a `ckanPackageShowUrl + "?id=" + URLEncoder.encode(datasetId, UTF_8)` con `HttpURLConnection` (mismo manejo que `downloadCsvData`: código distinto de 200 lanza `OpenDataServiceException`, `disconnect()` en `finally`).
- Lee la respuesta con `JsonParser`. Exige `success == true` y `result.resources` como lista.
- Devuelve el `url` del primer recurso cuyo `format` coincide con el pedido sin distinguir mayúsculas y cuyo `url` no está vacío. No usa la posición, el `id` ni el `name` del recurso.
- Si falla la red, el JSON está mal formado, `success` no es `true` o no hay recurso con ese formato, lanza `OpenDataServiceException` con el dataset y el formato.
- Guarda el resultado en un `Map<String,String>` de la instancia, con clave `datasetId + "|" + format`, para llamar una sola vez por servicio.
- `readRealTimeCsvData` y los demás métodos pasan a `downloadCsvData(resolveResourceUrl(DATASET, "CSV"), ...)`.
- Las pruebas apuntan `ckanPackageShowUrl` a un `HttpServer` local. El JSON de `package_show` de cada dataset se guarda como fixture (`package-show-*.json`).
### Lectura por páginas

Los recursos de `ciudadesabiertas.madrid.es` son paginados. Cada respuesta (CSV y XML) trae las cabeceras HTTP `page`, `pageSize`, `pageRecords` y `totalRecords`. El XML repite esos valores como elementos, que `XmlRecordReader` ignora. `?page=N` devuelve la página N y una página más allá del final devuelve `pageRecords = 0`.

`downloadCsvData` y `downloadXmlRecords` leen por páginas de forma transparente:

1. Piden la URL publicada tal cual (página 1, con su `pageSize`).
2. Si la respuesta no trae la cabecera `totalRecords`, devuelven esa única página (episodios y energía no son paginados).
3. Si la trae, acumulan `pageRecords` y piden `page=N+1` (se añade o se sustituye el parámetro `page`, sin tocar el resto de la consulta) hasta que lo acumulado sea igual a `totalRecords`.
4. Cada página CSV salta su cabecera. Las listas de todas las páginas se concatenan en orden.
5. Lanzan `OpenDataServiceException` si una página devuelve `pageRecords = 0` antes de llegar al total, si el total acumulado al final no coincide con `totalRecords`, o si se superan 1000 páginas.

La cuenta usa los valores de las cabeceras, no las líneas del CSV, porque un campo entrecomillado puede ocupar varias líneas. `readCsv(InputStream, ...)` y `readXmlRecords(InputStream)` no cambian: la paginación solo existe en los métodos `download*`.
### Episodios

Clase de dominio `org.opendata.madrid.domain.Episode`, POJO con `@Data`:

| Campo | Tipo | NO2 | Ozono |
| --- | --- | --- | --- |
| `start` | `ZonedDateTime` | fecha y hora inicio | igual |
| `end` | `ZonedDateTime` | fecha y hora fin | igual |
| `episode` | `Integer` | `EPISODIO` | igual |
| `protocol` | `String` | vacío | `PROTOCOLO` (vacío si el fichero tiene 7 campos) |
| `scenario` | `String` | `ESCENARIO` (1, 2, 3, 4, ALERTA) | `ESCENARIO` |
| `measure` | `String` | `MEDIDA` | `MEDIDA` |
| `geographicScope` | `String` | `ÁMBITO GEOGRÁFICO` | vacío |
| `categoryA`, `categoryB`, `categoryC`, `categoryEco`, `categoryZero` | `boolean` | `1` es `true`, vacío es `false` | `false` |

Servicio `org.opendata.madrid.services.MadridAirQualityEpisodeService extends MadridOpenDataService<Episode>`:

```java
public List<Episode> readNo2Episodes() throws OpenDataServiceException;   // CSV ISO-8859-1, ';', salta cabecera
public List<Episode> readOzoneEpisodes() throws OpenDataServiceException; // igual

List<Episode> toNo2Episodes(String[] line);    // visible en el paquete, para pruebas
List<Episode> toOzoneEpisodes(String[] line);
```

- NO2: dataset `300403-0-calidad-aire-episodios-no2`, formato CSV. `package_show` devuelve hoy una URL en `airedemadrid.madrid.es` (`JUEGO_DATOS_activacion_protocolo_NO2.csv`), no en `datos.madrid.es`.
- Ozono: dataset `300402-0-calidad-aire-episodios-ozono`, formato CSV. Hoy la URL está en `airedemadrid.madrid.es` (`JUEGO_DATOS_activacion_protocolo_O3.csv`).
- Verificado el 7 de diciembre de 2026 con el host nuevo: ambos CSV responden 200, no tienen BOM y se decodifican bien como ISO-8859-1 (tildes correctas). NO2 tiene 13 campos. Ozono tiene 8, con `PROTOCOLO` y la cabecera corrupta `16:08`. La prueba `live` queda como regresión.
- Cada línea con formato incorrecto (campos de menos, número o fecha inválidos) se registra con `log.error("...: {}", ...)` y se omite. Las líneas vacías se omiten sin registrar.
- `toOzoneEpisodes` decide por `line.length`: 8 campos incluye `PROTOCOLO` en la posición 5. 7 campos sigue la documentación oficial.

### Consumo de energía en edificios municipales

Clase de dominio `org.opendata.madrid.domain.EnergyConsumption`, POJO con `@Data`:

| Posición CSV | Campo | Tipo | Notas |
| --- | --- | --- | --- |
| 0 y 1 | `period` | `java.time.YearMonth` | `AÑO` y `MES` |
| 2 | `buildingId` | `Integer` | `ID` |
| 3 | `buildingType` | `String` | `TIPOEDIFICIO`, texto sin normalizar |
| 4 | `buildingName` | `String` | `EDIFICIO` |
| 5 | `address` | `String` | `DIRECCION`, puede contener saltos de línea |
| 6 y 7 | `districtName`, `districtCode` | `String`, `Integer` | |
| 8 y 9 | `neighbourhoodName`, `neighbourhoodCode` | `String`, `Integer` | |
| 10 y 11 | `utmX`, `utmY` | `Double` | vacío es `null` |
| 12 y 13 | `longitude`, `latitude` | `Double` | vacío es `null` |
| 14 | `sensor` | `String` | |
| 15 | `sensorType` | `SensorType` | desconocido es `null` |
| 16 | `energyClass` | `EnergyClass` | desconocido es `null` |
| 17 | `sensorGroup` | `String` | puede estar vacío o ser un espacio |
| 18 | `unit` | `EnergyUnit` | desconocido es `null` |
| 19 | `consumption` | `Double` | vacío es `null`; los negativos se conservan |

Servicio `org.opendata.madrid.services.MadridBuildingEnergyDataService extends MadridOpenDataService<EnergyConsumption>`:

```java
public List<EnergyConsumption> readMonthlyData() throws OpenDataServiceException; // CSV UTF-8, ';', salta cabecera

List<EnergyConsumption> toEnergyConsumption(String[] line); // visible en el paquete, para pruebas
```

- URL: dataset `300430-0-consumo-energia-edificios`, formato CSV (el recurso XLSX se ignora por formato). Hoy `package_show` devuelve `.../300430-0-consumo-energia-edificios-csv/download/datos-abiertos_consumo-energia-edificios.csv`, distinto del nombre de fichero que usaba la versión anterior del diseño.
- Usa `downloadCsvData(url, UTF_8, ';', true, this::toEnergyConsumption)`. `CsvReader` junta las líneas partidas dentro de comillas en un único registro.
- Si faltan campos (menos de 20) o `AÑO`, `MES` o `ID` no son enteros, registra `log.error` y omite la fila. Las filas vacías se omiten sin registrar.
- Para `TIPO`, `CLASE` y `UNIDADES` llama a `getByCode`. Si el valor no existe, registra `log.warn`, deja el campo en `null` y conserva la fila.
- Los números opcionales usan `Double.valueOf` solo si el texto no está vacío. Un texto no numérico en un campo opcional deja el campo en `null` y registra `log.warn`.
- El fichero pesa unos 10 MB. Se lee en una sola pasada y se acumula en una lista, lo que es aceptable para unas 37.000 filas.

### Enums

- `Magnitude`: se añade `METAPARAXILENO(431, "Metaparaxileno", "MPX", Unit.MILLIG_M3)`. El resto de códigos de los anexos ya existe.
- `Technique`: ya contiene 06, 08, 38, 47, 48, 59 y 98. Sin cambios.
- `SensorType` (`EXTERNAL("Externo")`, `PROCESSED("Procesado")`, `TELEMETRY("telemedida")`), `EnergyClass` (`ACTIVE("Energía activa")`, `REACTIVE("Energía reactiva")`, `GAS("Gas")`) y `EnergyUnit` (`KWH("kWh")`, `KVARH("kvarh")`, `M3("m3")`): nuevos, en `enums`. Cada uno tiene `getByCode(String)` que compara con `equalsIgnoreCase` y lanza `IllegalArgumentException` si no existe, igual que `Magnitude`.
- `MeasureStatus`: sin cambios. Su método `getByCode` compara con la descripción y no se usa en la lectura.

## Data Models

Registro de medición (CSV y XML actual), campos por posición:

| Posición | Campo | Ejemplo |
| --- | --- | --- |
| 0 | `PROVINCIA` | `28` |
| 1 | `MUNICIPIO` | `079` |
| 2 | `ESTACION` | `11` |
| 3 | `MAGNITUD` | `12` |
| 4 | `PUNTO_MUESTREO` | `28079011_12_8` (vacío en meteorología) |
| 5 a 7 | `ANO`, `MES`, `DIA` | `2026`, `12`, `06` |
| 8 a 55 | `H01`, `V01` a `H24`, `V24` | `96`, `V` |

Una fila con 56 campos se interpreta como horaria. Cada par (`Hnn`, `Vnn`) produce un `Measure` con `type = HOURLY`, `dateTime` igual a las 00:00 de Madrid más `nn` horas, `value` igual al número y `status` igual a `V` o `N`.

## Error Handling

| Situación | Resultado |
| --- | --- |
| Respuesta HTTP distinta de 200 | `OpenDataServiceException` con el código recibido |
| `package_show` con `success` distinto de `true`, JSON mal formado o sin recurso del formato pedido | `OpenDataServiceException` con el dataset y el formato |
| Paginación incompleta (página vacía antes del total, total distinto de `totalRecords` o más de 1000 páginas) | `OpenDataServiceException` con la URL y los totales |
| Error de red, de CSV o de XML | `OpenDataServiceException` con la causa original |
| Registro de medición con magnitud o provincia desconocida | `log.error` y se omite el registro, sin afectar al resto |
| `Validation_Code` distinto de `V` | `Measure` con `status = N` |
| Línea de episodio inválida | `log.error` y se omite la línea |
| Fila de consumo con año, mes o ID no numéricos, o con menos de 20 campos | `log.error` y se omite la fila |
| Valor de `TIPO`, `CLASE` o `UNIDADES` desconocido, o número opcional no numérico | `log.warn`, campo en `null` y se conserva la fila |

## Testing Strategy

- **Pruebas unitarias sin red**: leen fixtures de `src/test/resources` mediante `readCsv(InputStream, ...)` y `readXmlRecords(InputStream)`.
  - `realtime-air.csv` y `realtime-air.xml` (formato actual, pocas filas reales con 56 campos y BOM).
  - `horario.xml` (formato antiguo, ya existente), para comprobar que el lector acepta ambos formatos.
  - `accumulated-air.csv`, `accumulated-air.xml`, `realtime-weather.csv`, `realtime-weather.xml`.
  - `episodes-no2.csv` y `episodes-ozone.csv` en ISO-8859-1, con la cabecera corrupta del ozono.
  - `energy-consumption.csv` en UTF-8 con BOM, con una dirección con salto de línea entre comillas, `EXTERNO` y `kVArh`, un consumo vacío, un consumo negativo, `#N/D` y la unidad `0`.
  - Un registro con `Validation_Code` distinto de `V` (requisito 13.4).
  - `package-show-212531.json`, `package-show-300403.json` y `package-show-300430.json`: respuestas reales de `package_show` recortadas, con recursos en orden distinto, formatos en mayúsculas y minúsculas, y recursos `API` y `PDF` que deben ignorarse. Se sirven con `HttpServer` local.
- **Pruebas de caracterización**: antes de subir versiones, una prueba guarda como constantes los `Measure` esperados al leer los fixtures actuales `horario.xml` (con JAXB, que aún existe) y una línea CSV de 56 campos. Cuando se elimine JAXB, la misma prueba lee `horario.xml` con `XmlRecordReader` y compara con las mismas constantes (requisitos 6.7 y 7.7).
- **Pruebas con red**: las existentes en `MadridAirQualityDataServiceTest` y `MadridWeatherDataServiceTest`, con `@Tag("live")`. Se eliminan las pruebas con red de TXT junto con los métodos. Se añaden pruebas con red para los métodos acumulados y de episodios.
- **Pruebas del POM**: `mvn clean package -DskipTests`, `mvn test` y `mvn -Pgenerate-openapi generate-sources` (requisitos 1 a 5), `mvn -Pgenerate-openapi compile` y `mvn dependency:tree -Dscope=runtime` (requisito 16). La comprobación de versiones es una revisión del `pom.xml` y de `mvn versions:display-dependency-updates` en el informe de cambios.
- **Pruebas basadas en propiedades**: `jqwik` 1.10.2, con al menos 100 iteraciones por propiedad (`@Property(tries = 100)`). Se aplican a los parseadores, que son funciones puras sobre `String[]`, y a `CsvReader`, que se compara con `opencsv` (en ámbito `test`) como modelo de referencia.

Se usan pruebas de ejemplo (no propiedades) para las versiones del POM, las URLs, la compilación, las clases de enum y la ausencia de métodos TXT, porque son configuración o catálogos fijos.

## Correctness Properties

*Una propiedad es una característica que debe cumplirse para todas las ejecuciones válidas del sistema. Cada propiedad se implementa como una prueba de `jqwik` con `@Property(tries = 100)` como mínimo.*

### Property 1: El XML actual y el CSV producen las mismas mediciones

*Para todo* registro horario válido (con o sin `PUNTO_MUESTREO`), escrito como XML en el formato actual (`record` con nombres en mayúsculas) o en el formato antiguo (`Dato_Horario` con nombres en minúsculas y espacio de nombres), con los elementos en cualquier orden y con elementos de cabecera extra fuera del registro, `XmlRecordReader` seguido de `toMeasures` produce la misma lista de `Measure` que convertir la línea CSV equivalente.

**Validates: Requirements 6.5, 7.5, 18.1, 18.2, 18.3, 18.4**

### Property 2: Cada par valor y código produce una medición en su hora

*Para todo* registro horario válido con fecha `d` y 24 pares (`Hnn`, `Vnn`), `toMeasures` devuelve 24 `Measure` en orden. La medición `nn` tiene `dateTime` igual a las 00:00 de `d` en `Europe/Madrid` más `nn` horas. Su zona es `Europe/Madrid` con cualquier zona por defecto de la JVM. Su `value` es igual al número escrito en `Hnn`, también cuando usa punto decimal.

**Validates: Requirements 12.3, 12.4, 12.10**

### Property 3: El estado de la medición depende solo del código de validación

*Para todo* registro horario válido y toda letra de validación `c`, la medición asociada tiene `status = V` si `c` es `V` y `status = N` en cualquier otro caso. Ningún registro se pierde por el valor de `c`.

**Validates: Requirements 12.1, 12.2**

### Property 4: El campo de punto de muestreo no influye en el resultado

*Para todo* registro horario válido, los `Measure` resultantes son iguales si `PUNTO_MUESTREO` está vacío, ausente o relleno con cualquier texto.

**Validates: Requirements 12.8**

### Property 5: El BOM UTF-8 no cambia el resultado de la lectura de CSV

*Para todo* contenido CSV válido, `readCsv` devuelve la misma lista si los bytes empiezan por el BOM UTF-8 que si no lo hacen.

**Validates: Requirements 12.9, 17.5**

### Property 6: Una respuesta HTTP distinta de 200 produce una excepción

*Para todo* código de estado HTTP entre 400 y 599 devuelto por el servidor, `downloadCsvData` y `downloadXmlRecords` lanzan `OpenDataServiceException`.

**Validates: Requirements 6.8, 7.8, 8.5, 9.5, 10.9, 11.9**

### Property 7: Ida y vuelta de episodios de NO2

*Para todo* `Episode` de NO2 válido (fechas y horas en `dd/MM/yyyy` y `H:mm`, escenario en {1, 2, 3, 4, ALERTA}, textos con tildes y ñ, cualquier combinación de las cinco categorías), escribir su línea CSV en ISO-8859-1 con separador `;`, leerla con `readCsv` y convertirla con `toNo2Episodes` devuelve un único `Episode` igual al original. Las categorías marcadas se escriben como `1` y las demás como vacío.

**Validates: Requirements 10.1, 10.2, 10.4, 10.5, 10.6, 10.7**

### Property 8: Ida y vuelta de episodios de ozono

*Para todo* `Episode` de ozono válido (escenario en {INFORMACIÓN A LA POBLACIÓN, ALERTA}, medida con comas y comillas dobles escapadas), su línea CSV de 8 campos (con `PROTOCOLO`) y su línea de 7 campos (sin él) producen un único `Episode` igual al original. El `Episode` de 8 campos conserva el protocolo y el de 7 campos lo deja vacío. El ámbito geográfico queda vacío y las cinco categorías quedan en `false` en ambos casos.

**Validates: Requirements 11.1, 11.2, 11.4, 11.5, 11.6, 11.7**

### Property 9: Las líneas de episodio inválidas se omiten sin afectar a las válidas

*Para toda* lista de líneas que mezcla líneas válidas e inválidas (campos de menos, número de episodio no numérico, fecha o hora mal formada), el resultado de convertir la lista completa es igual al de convertir solo las líneas válidas, en el mismo orden, para NO2 y para ozono.

**Validates: Requirements 10.8, 11.8**

### Property 10: Ida y vuelta de filas de consumo de energía

*Para todo* `EnergyConsumption` válido (período entre 2020-01 y 2030-12, texto con tildes, comas, punto y coma, comillas dobles y saltos de línea en la dirección, coordenadas y consumo `Double` o vacíos, consumo negativo, tipo de edificio y grupo cualesquiera), escribir su fila como CSV con `;`, con o sin BOM UTF-8 al inicio, leerla con `readCsv` y convertirla con `toEnergyConsumption` devuelve un único `EnergyConsumption` igual al original.

**Validates: Requirements 14.1, 14.3, 14.4, 14.5, 14.6, 14.7, 14.8, 14.9, 14.12**

### Property 11: Los enums de energía ignoran las mayúsculas

*Para todo* valor documentado de `SensorType`, `EnergyClass` y `EnergyUnit` y toda combinación de mayúsculas y minúsculas de ese texto, `getByCode` devuelve la misma constante que con el valor documentado.

**Validates: Requirements 14.10**

### Property 12: Los valores codificados desconocidos no hacen perder la fila

*Para toda* fila válida en la que `TIPO`, `CLASE` o `UNIDADES` se sustituye por un texto que no es un valor documentado (ni en mayúsculas ni en minúsculas), el resultado contiene un único `EnergyConsumption` con ese campo en `null` y el resto de campos iguales a los de la fila original.

**Validates: Requirements 14.11**

### Property 13: Las filas de consumo inválidas se omiten sin afectar a las válidas

*Para toda* lista de filas que mezcla filas válidas con filas de menos de 20 campos o con año, mes o ID no enteros, convertir la lista completa devuelve lo mismo que convertir solo las filas válidas, en el mismo orden.

**Validates: Requirements 14.13**

### Property 14: `CsvReader` devuelve lo mismo que `opencsv`

*Para toda* lista de registros cuyos campos son cadenas arbitrarias (con separador, comillas dobles, CR, LF, tabuladores, tildes y campos vacíos), escrita con `CSVWriter` de `opencsv` (con y sin comillas en todos los campos, separador `;` o `,`, terminador LF o CRLF), `CsvReader` devuelve exactamente la misma lista de registros.

**Validates: Requirements 17.1, 17.2, 17.3, 17.4, 17.8**

### Property 15: `JsonParser` recupera cualquier documento JSON válido

*Para todo* árbol generado de objetos, listas, cadenas (con tildes, comillas, barras invertidas, saltos de línea y caracteres de control), números, booleanos y `null`, escrito como JSON con escapes (`\"`, `\\`, `\n`, `\uXXXX`) y espacios arbitrarios entre elementos, `JsonParser.parse` devuelve un árbol igual al original.

**Validates: Requirements 19.6**

### Property 16: La URL resuelta es la del primer recurso con el formato pedido

*Para toda* respuesta `package_show` con `success = true` y una lista de recursos con formatos y URLs arbitrarios (en cualquier orden, con el formato en mayúsculas o minúsculas, con recursos `API`, `PDF` y `JSON` intercalados), `resolveResourceUrl(id, "CSV")` devuelve el `url` del primer recurso cuyo formato es `CSV` sin distinguir mayúsculas, y lo mismo con `XML`. Una segunda llamada con el mismo dataset y formato no hace otra petición HTTP.

**Validates: Requirements 19.1, 19.2, 19.3, 19.4**

### Property 17: Una respuesta `package_show` inválida produce una excepción

*Para toda* respuesta que sea un estado HTTP entre 400 y 599, un JSON mal formado, un JSON con `success` distinto de `true` o una lista de recursos sin el formato pedido, `resolveResourceUrl` lanza `OpenDataServiceException`.

**Validates: Requirements 19.5**
### Property 18: Las páginas concatenadas equivalen a la respuesta completa

*Para todo* conjunto de registros (CSV de 56 campos o XML en el formato actual) partido en páginas de tamaño arbitrario entre 1 y el número de registros, servido por un `HttpServer` local con las cabeceras `page`, `pageRecords` y `totalRecords`, `downloadCsvData` y `downloadXmlRecords` devuelven la misma lista que una única respuesta con todos los registros. Si el servidor devuelve una página vacía antes de llegar a `totalRecords`, o un total distinto, lanzan `OpenDataServiceException`. Si la respuesta no trae `totalRecords`, se hace una sola petición.

**Validates: Requirements 20.1, 20.2, 20.3, 20.4**
## Property Test Plan

| Propiedad | Generadores de `jqwik` | Prueba |
| --- | --- | --- |
| 1 | Provincia, municipio, estación, magnitud en catálogo, fecha válida, 24 valores `Double` o enteros, 24 letras, formato XML actual o antiguo, orden de elementos aleatorio | `MeasureMappingPropertyTest.xmlAndCsvAreEquivalent` |
| 2 | Igual que la 1, zona por defecto aleatoria con `TimeZone.setDefault` restaurada en `finally` | `MeasureMappingPropertyTest.hoursAndZone` |
| 3 | Letras `Arbitraries.chars().alpha()` | `MeasureMappingPropertyTest.statusFromValidationCode` |
| 4 | `PUNTO_MUESTREO` vacío, ausente o cadena arbitraria | `MeasureMappingPropertyTest.samplingPointIgnored` |
| 5 | Listas de líneas CSV con 56 campos | `CsvReadingPropertyTest.bomInvariance` |
| 6 | Estados 400 a 599 con `com.sun.net.httpserver.HttpServer` en `localhost` | `OpenDataServiceHttpPropertyTest.nonOkThrows` |
| 7 | Episodios con fechas de 2018 a 2030, categorías booleanas, textos con tildes | `EpisodePropertyTest.no2RoundTrip` |
| 8 | Episodios de ozono con 7 y 8 campos | `EpisodePropertyTest.ozoneRoundTrip` |
| 9 | Mezcla de líneas válidas y generadores de líneas inválidas | `EpisodePropertyTest.invalidLinesSkipped` |
| 10 | Períodos, textos con caracteres especiales, `Double` y `null` para coordenadas y consumo, BOM opcional, escritura con `CSVWriter` de opencsv | `EnergyConsumptionPropertyTest.roundTrip` |
| 11 | Valores documentados con mayúsculas y minúsculas aleatorias por carácter | `EnergyEnumPropertyTest.caseInsensitive` |
| 12 | Filas válidas con un texto aleatorio que no coincide con ningún valor documentado | `EnergyConsumptionPropertyTest.unknownCodedValueKeepsRow` |
| 13 | Mezcla de filas válidas y filas cortas o con enteros inválidos | `EnergyConsumptionPropertyTest.invalidRowsSkipped` |
| 14 | Listas de registros con campos de texto arbitrario, separador, terminador y política de comillas aleatorios | `CsvReaderPropertyTest.matchesOpencsv` |
| 15 | Árboles JSON aleatorios (mapas, listas, cadenas con escapes, números, booleanos, null), espacios aleatorios | `JsonParserPropertyTest.roundTrip` |
| 16 | Listas de recursos con formato, mayúsculas y orden aleatorios, `HttpServer` local | `CkanResolverPropertyTest.picksFirstMatchingFormat` |
| 17 | Estados 400 a 599, JSON truncado, `success=false`, recursos sin el formato pedido | `CkanResolverPropertyTest.invalidResponseThrows` |
| 18 | Registros de 1 a 200 filas, tamaño de página aleatorio, páginas vacías o totales erróneos, con y sin cabeceras, `HttpServer` local | `PagingPropertyTest.pagesEqualSingleResponse` y `incompleteThrows` |

Cada prueba lleva el comentario `Feature: update-dependencies, Property N: <título>`.

## Requirements Coverage

| Requisito | Cubierto por |
| --- | --- |
| 1 a 2 | Tabla de `pom.xml`; revisión del POM |
| 3 | `mvn clean package -DskipTests`, `mvn test`, `mvn -Pgenerate-openapi generate-sources` |
| 4 | Pruebas de caracterización y compilación con las firmas públicas sin cambios |
| 5 | Informe de cambios; actualización de `.kiro/steering/tech.md` |
| 6 a 9 | Tabla de URLs, `XmlRecordReader`, Properties 1, 2, 3, 4, 6; pruebas `@Tag("live")` |
| 10 y 11 | `Episode`, `MadridAirQualityEpisodeService`, Properties 7, 8, 9 |
| 12 | `DateTimeHelper`, `buildMeasure`, `Magnitude`, Properties 2 a 5 |
| 14 | `EnergyConsumption`, `MadridBuildingEnergyDataService`, enums de energía, Properties 10 a 13 |
| 16 | Tabla de dependencias resultantes; `mvn dependency:tree`; `mvn -Pgenerate-openapi compile` |
| 17 | `CsvReader`, Property 14 y pruebas de ejemplo (línea vacía, comillas sin cerrar) |
| 18 | `XmlRecordReader`, Property 1 y pruebas de ejemplo (XML mal formado, DTD) |
| 15 | Fixture `energy-consumption.csv` y pruebas sin red |
| 19 | `CkanResourceResolver` (`resolveResourceUrl`), `JsonParser`, Properties 15, 16, 17 y pruebas `@Tag("live")` sobre los 6 datasets |
| 20 | Lectura por páginas en `downloadCsvData` y `downloadXmlRecords`, Property 18 y prueba `@Tag("live")` que compara el número de `Measure` con `totalRecords` |
| 13 | Fixtures y pruebas descritas en Testing Strategy |
