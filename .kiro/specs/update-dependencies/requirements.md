# Requirements Document

## Introduction

Esta funcionalidad actualiza las dependencias y los plugins Maven declarados en el `pom.xml` del módulo `opendata-madrid` a su última versión estable disponible a fecha actual (diciembre de 2026). La versión del propio proyecto (`2.0-SNAPSHOT`) no cambia. El objetivo es que la librería siga compilando con Java 25, que las pruebas offline pasen y que el comportamiento público no cambie.

La librería está pensada para usarse dentro de otros proyectos, por lo que también reduce sus dependencias. Hoy arrastra 19 jars en tiempo de ejecución. Solo `slf4j-api` debe quedar: se eliminan las dependencias que el JDK ya cubre (`commons-io`, JAXB y `opencsv`, sustituidos por lectores propios basados en `java.io` y StAX), y las que solo usa el cliente OpenAPI opcional (Jackson y `jakarta.annotation-api`) pasan al perfil `generate-openapi`.

La actualización también cubre los datos de calidad del aire en tiempo real. Estos datos se publican en el conjunto https://datos.madrid.es/dataset/212531-0-calidad-aire-tiempo-real, que se actualiza cada 20 minutos (minutos 15, 35 y 55) y ofrece sus recursos en formatos CSV y XML. La librería debe seguir leyendo esos recursos con las dependencias actualizadas.

Lo mismo se aplica a los datos meteorológicos en tiempo real acumulado, publicados en https://datos.madrid.es/dataset/300754-0-meteorologia-tiempo-real-acumula. Este conjunto se actualiza también cada 20 minutos (minutos 15, 35 y 55) y ofrece cuatro recursos.

Además, la librería debe leer otros cuatro conjuntos de datos:

- Datos meteorológicos en tiempo real: https://datos.madrid.es/dataset/300392-0-meteorologia-tiempo-real (cuatro recursos, actualización cada 20 minutos).
- Calidad del aire en tiempo real acumulado: https://datos.madrid.es/dataset/300755-0-calidad-aire-tiempo-real-acumula (hasta los últimos 30 días).
- Episodios de alta contaminación por dióxido de nitrógeno: https://datos.madrid.es/dataset/300403-0-calidad-aire-episodios-no2 (un recurso CSV).
- Episodios de alta contaminación por ozono: https://datos.madrid.es/dataset/300402-0-calidad-aire-episodios-ozono (un recurso CSV).
- Consumo de energía en edificios municipales, datos mensuales: https://datos.madrid.es/dataset/300430-0-consumo-energia-edificios (recursos CSV y XLSX, actualización mensual hacia el día 10 del mes siguiente).

Los conjuntos de episodios describen medidas del protocolo (periodo, escenario, medida y alcance), no mediciones, por lo que requieren un modelo y un servicio nuevos. El conjunto de consumo de energía describe consumos mensuales por edificio y sensor, y también requiere un modelo y un servicio nuevos.

Los requisitos de formato se basan en la documentación oficial del Ayuntamiento de Madrid guardada en `opendata-madrid/docs`:

- `212531-4-calidad-aire-tiempo-real.md` y `300755-3-calidad-aire-tiempo-real-acumula.md` describen el mismo intérprete de ficheros de calidad del aire. Describen también el formato TXT, que queda fuera del alcance (ver más abajo).
- `300392-3-meteorologia-tiempo-real.md` y `300754-2-meteorologia-tiempo-real-acumula.md` son idénticos y describen el intérprete de ficheros meteorológicos. Describen también el formato TXT, que queda fuera del alcance.
- `300403-1-calidad-aire-episodios-no2.md` y `300402-1-calidad-aire-episodios-ozono.md` describen los ficheros CSV de episodios, separados por punto y coma.
- `300430-2-consumo-energia-edificios.md` describe las 20 columnas del CSV de consumo de energía en edificios municipales (versión de mayo de 2024).

La documentación no describe ningún formato JSON. Por eso el recurso JSON de los conjuntos de calidad del aire y de meteorología queda fuera del alcance.

La comprobación de los recursos publicados el 6 de diciembre de 2026 muestra cuatro diferencias entre el código actual y el portal, que los requisitos cubren:

- El host `www.mambiente.madrid.es`, que usan hoy `MadridAirQualityDataService` y `MadridWeatherDataService`, ya no se resuelve (NXDOMAIN). Los recursos se publican ahora en `datos.madrid.es`.
- Los conjuntos de tiempo real y acumulado publican CSV, XML y JSON. Ya no publican TXT, por lo que se eliminan de la librería los métodos de lectura de TXT.
- El XML actual tiene la raíz `Result` con elementos `record` y nombres de campo en mayúsculas, sin espacio de nombres. El XML de la documentación (`Datos`, `Dato_Horario`) es el formato antiguo, que el lector XML nuevo también acepta.
- Los CSV de calidad del aire y meteorología son UTF-8 con BOM. Los CSV de episodios están en ISO-8859-1. El CSV de ozono tiene ocho campos, porque añade el campo `PROTOCOLO` que la documentación no recoge, y su cabecera está corrupta.

La comprobación del CSV de consumo de energía publicado el 6 de diciembre de 2026 muestra un fichero UTF-8 con BOM de unos 10 MB y 36.572 filas de datos desde 2020. Difiere de la documentación en estos puntos, que los requisitos cubren:

- 90 filas tienen saltos de línea dentro de campos entrecomillados (direcciones).
- Los valores de `TIPO` y `UNIDADES` varían en mayúsculas (`Externo` y `EXTERNO`, `kvarh` y `kVArh`), y `CLASE` usa `Energía Reactiva` donde la documentación dice `Energía reactiva`.
- `TIPOEDIFICIO` tiene 11 valores: los 9 documentados (con `Centros sociales` en minúscula) más la variante `Centros Mixtos` y el valor `#N/D`.
- `UNIDADES` contiene el valor `0` en 2 filas, `CONSUMO` está vacío en 19 filas y es negativo en 55, y 2 filas no tienen coordenadas.
- `GRUPO` está vacío en la mayoría de las filas.

## Glossary

- **Build**: Proceso Maven del módulo `opendata-madrid` (`mvn clean package`).
- **POM**: Archivo `opendata-madrid/pom.xml`.
- **Dependency**: Artefacto declarado en la sección `dependencies` del POM, incluidos los de ámbito `provided`, `runtime` y `test`.
- **Plugin**: Plugin Maven declarado en `build/plugins` o en el perfil `generate-openapi` del POM.
- **Stable_Version**: Versión publicada en Maven Central que no es SNAPSHOT, alpha, beta, milestone ni release candidate.
- **Latest_Compatible_Version**: La Stable_Version más reciente de un artefacto que mantiene la compatibilidad del Build con Java 25 y con el resto de artefactos del POM.
- **Offline_Tests**: Pruebas JUnit que usan los fixtures de `src/test/resources` y no requieren red.
- **Live_Tests**: Pruebas JUnit que llaman a las URLs reales de datos abiertos de Madrid.
- **Air_Quality_Dataset**: Conjunto de datos "Calidad del aire. Datos en tiempo real" del portal https://datos.madrid.es/dataset/212531-0-calidad-aire-tiempo-real.
- **Air_Quality_Data_Service**: Clase `MadridAirQualityDataService`, que lee los recursos CSV y XML del Air_Quality_Dataset y los convierte en objetos `Measure`.
- **Weather_Dataset**: Conjunto de datos "Datos meteorológicos. Datos en tiempo real acumulado" del portal https://datos.madrid.es/dataset/300754-0-meteorologia-tiempo-real-acumula.
- **Weather_Data_Service**: Clase `MadridWeatherDataService`, que lee los recursos CSV y XML del Weather_Dataset y los convierte en objetos `Measure`.
- **Weather_Realtime_Dataset**: Conjunto "Datos meteorológicos. Datos en tiempo real" del portal https://datos.madrid.es/dataset/300392-0-meteorologia-tiempo-real.
- **Air_Quality_Accumulated_Dataset**: Conjunto "Calidad del aire. Datos en tiempo real acumulado" del portal https://datos.madrid.es/dataset/300755-0-calidad-aire-tiempo-real-acumula.
- **No2_Episodes_Dataset**: Conjunto "Calidad del aire. Episodios de alta contaminación atmosférica por dióxido de nitrógeno" del portal https://datos.madrid.es/dataset/300403-0-calidad-aire-episodios-no2.
- **Ozone_Episodes_Dataset**: Conjunto "Calidad del aire. Episodios de alta contaminación atmosférica por ozono" del portal https://datos.madrid.es/dataset/300402-0-calidad-aire-episodios-ozono.
- **Official_Docs**: Documentación oficial del Ayuntamiento de Madrid sobre los ficheros de datos, guardada en `opendata-madrid/docs`.
- **Validation_Code**: Código de una letra que acompaña a cada valor de medición (`V01` a `V24` en CSV y XML). Según la Official_Docs, solo los datos con código `V` son válidos.
- **Legacy_Host**: Host `www.mambiente.madrid.es`, usado por los servicios actuales y que ya no se resuelve.
- **Current_Xml_Format**: Formato XML publicado hoy: elemento raíz `Result`, un elemento `record` por registro y campos en mayúsculas (`PROVINCIA`, `MUNICIPIO`, `ESTACION`, `MAGNITUD`, `PUNTO_MUESTREO` opcional, `ANO`, `MES`, `DIA`, `H01` a `H24` y `V01` a `V24`), sin espacio de nombres.
- **Legacy_Xml_Format**: Formato XML de la Official_Docs: elemento raíz `Datos` en el espacio de nombres `http://bdca` con elementos `Dato_Horario`. Es el formato de la fixture `horario.xml`.
- **Madrid_Time**: Hora local de Madrid (zona `Europe/Madrid`, UTC+1 o UTC+2 según la época del año), en la que se expresan los datos horarios.
- **Episode**: Clase de dominio nueva, un POJO `@Data` en el paquete `domain`. Representa una línea de un fichero de episodios, es decir, una medida adoptada por el protocolo de episodios de contaminación. Sus campos son fecha y hora de inicio, fecha y hora de fin, número de episodio, protocolo (solo ozono), escenario, medida y, solo en los episodios de NO2, ámbito geográfico y categorías ambientales A, B, C, ECO y CERO.
- **Episode_Service**: Clase nueva `MadridAirQualityEpisodeService`, que extiende `MadridOpenDataService` y convierte los recursos de la No2_Episodes_Dataset y la Ozone_Episodes_Dataset en objetos `Episode`.
- **Energy_Dataset**: Conjunto "Consumo de energía en edificios municipales. Datos mensuales" del portal https://datos.madrid.es/dataset/300430-0-consumo-energia-edificios.
- **EnergyConsumption**: Clase de dominio nueva, un POJO `@Data` en el paquete `domain`. Representa una fila del CSV del Energy_Dataset: mes y año, edificio, ubicación, sensor, clase de energía, unidad y consumo.
- **Energy_Service**: Clase nueva `MadridBuildingEnergyDataService`, que extiende `MadridOpenDataService` y convierte el CSV del Energy_Dataset en objetos `EnergyConsumption`.
- **Energy_Enums**: Los enums nuevos `SensorType` (`Externo`, `Procesado`, `telemedida`), `EnergyClass` (`Energía activa`, `Energía reactiva`, `Gas`) y `EnergyUnit` (`kWh`, `kvarh`, `m3`), cada uno con un método `getByCode` que ignora mayúsculas y minúsculas.
- **Csv_Reader**: Clase nueva `CsvReader` del paquete `helpers`, que lee registros CSV con las clases de `java.io` y sustituye a `opencsv`.
- **Xml_Record_Reader**: Clase nueva `XmlRecordReader` del paquete `helpers`, que lee registros de medición XML con StAX (`javax.xml.stream`) y sustituye a JAXB.
- **Ckan_Api**: API CKAN del portal descrita en `https://datos.madrid.es/swagger/openapi.yaml`. La librería solo usa la operación `GET /api/3/action/package_show?id=<dataset>`.
- **Resource_Url_Resolver**: Método `resolveResourceUrl(datasetId, format)` de `OpenDataService`, que obtiene con la Ckan_Api la URL de descarga de un recurso.
- **Json_Parser**: Clase nueva `JsonParser` del paquete `helpers`, que lee JSON con clases del JDK y se usa solo para la respuesta de la Ckan_Api.
- **Paged_Resource**: Recurso de `ciudadesabiertas.madrid.es` cuya respuesta incluye las cabeceras HTTP `page`, `pageSize`, `pageRecords` y `totalRecords`, y que admite el parámetro `page`. El servidor limita `pageSize` a 4500.
- **Public_API**: Clases públicas de los paquetes `domain`, `enums`, `exceptions`, `helpers` y `services` del módulo.

## Requirements

### Requirement 1: Versiones actualizadas

**User Story:** Como mantenedor de la librería, quiero que cada dependencia y plugin del POM use su última versión estable compatible, para recibir correcciones de errores y de seguridad.

#### Acceptance Criteria

1. THE POM SHALL declare, for each Dependency, the Latest_Compatible_Version.
2. THE POM SHALL declare, for each Plugin, the Latest_Compatible_Version.
3. THE POM SHALL declare only Stable_Versions for Dependencies and Plugins.
4. THE POM SHALL keep the project version `2.0-SNAPSHOT` unchanged.
5. WHERE the profile `generate-openapi` is active, THE POM SHALL use the Latest_Compatible_Version of the `openapi-generator-maven-plugin`.

### Requirement 2: Coherencia entre familias

**User Story:** Como mantenedor, quiero que las versiones de la familia Jackson sean coherentes entre sí, para evitar conflictos al compilar el cliente OpenAPI.

#### Acceptance Criteria

1. THE POM SHALL declare the same version for `jackson-databind` and `jackson-datatype-jsr310`.
2. WHEN a Dependency version is shared by more than one artifact, THE POM SHALL define that version in a single property.

### Requirement 3: Build y pruebas

**User Story:** Como mantenedor, quiero que el Build siga funcionando tras la actualización, para no romper a los consumidores de la librería.

#### Acceptance Criteria

1. WHEN `mvn clean package -DskipTests` runs, THE Build SHALL finish successfully.
2. WHEN `mvn test` runs, THE Build SHALL pass all Offline_Tests.
3. WHEN `mvn -Pgenerate-openapi generate-sources` runs, THE Build SHALL finish successfully.
4. THE Build SHALL compile with `maven.compiler.release` set to 25.
5. THE Build SHALL keep Lombok configured as an annotation processor using the same Lombok version as the `provided` Dependency.

### Requirement 4: API pública estable

**User Story:** Como usuario de la librería, quiero que la API pública no cambie, para no tener que modificar mi código.

#### Acceptance Criteria

1. THE Public_API SHALL keep the same class names, method signatures and package names after the update, except for the methods `readRealTimeTxtData` of the Air_Quality_Data_Service and the Weather_Data_Service, and the JAXB classes `Datos`, `DatoHorario` and `DatoDiario` and the class `ObjectHelper`, which are removed.
2. IF a new Dependency version requires a source change to compile, THEN THE Build SHALL apply the smallest change that preserves the Public_API behavior.
3. IF the Latest_Compatible_Version of a Dependency breaks the Build or the Offline_Tests and no source change can fix it, THEN THE POM SHALL keep the most recent Stable_Version that passes the Offline_Tests.

### Requirement 5: Trazabilidad

**User Story:** Como mantenedor, quiero un registro claro de lo que cambió, para poder revisarlo y revertirlo.

#### Acceptance Criteria

1. WHEN the update finishes, THE POM SHALL list each changed Dependency or Plugin with its previous and new version in the change report delivered to the maintainer.
2. IF a Dependency or Plugin keeps an older version because of a compatibility limit, THEN THE change report SHALL state the reason.
3. THE update SHALL leave `target/`, `.idea/`, `.settings/`, `.classpath`, `.project` and `.factorypath` unmodified.
4. WHEN the update changes the versions listed in `.kiro/steering/tech.md`, THE steering file SHALL show the updated versions.

### Requirement 6: Datos de calidad del aire en tiempo real

**User Story:** Como usuario de la librería, quiero seguir obteniendo los datos de calidad del aire en tiempo real, para consumir las mediciones actuales de las estaciones de Madrid.

#### Acceptance Criteria

1. WHEN the Air_Quality_Data_Service reads the CSV resource of the Air_Quality_Dataset, THE Air_Quality_Data_Service SHALL return a non-empty list of `Measure` objects.
2. WHEN the Air_Quality_Data_Service reads the XML resource of the Air_Quality_Dataset, THE Air_Quality_Data_Service SHALL return a non-empty list of `Measure` objects.
3. THE Air_Quality_Data_Service SHALL read each resource from the URL published in the Downloads section of the Air_Quality_Dataset.
4. THE Air_Quality_Data_Service SHALL NOT use the Legacy_Host.
5. THE Air_Quality_Data_Service SHALL read the XML resource of the Air_Quality_Dataset in the Current_Xml_Format.
6. THE Air_Quality_Data_Service SHALL NOT provide a method that reads TXT resources, because the Air_Quality_Dataset no longer publishes a TXT resource.
7. WHEN the Air_Quality_Data_Service parses the offline fixtures `horario.csv` and `horario.xml`, THE Air_Quality_Data_Service SHALL return the same `Measure` values as before the update.
8. IF the download or parsing of a real-time resource fails, THEN THE Air_Quality_Data_Service SHALL throw an `OpenDataServiceException`.

### Requirement 7: Datos meteorológicos en tiempo real acumulado

**User Story:** Como usuario de la librería, quiero obtener los datos meteorológicos en tiempo real acumulado, para consumir las mediciones recientes de las estaciones meteorológicas de Madrid.

#### Acceptance Criteria

1. WHEN the Weather_Data_Service reads the CSV resource of the Weather_Dataset, THE Weather_Data_Service SHALL return a non-empty list of `Measure` objects.
2. WHEN the Weather_Data_Service reads the XML resource of the Weather_Dataset, THE Weather_Data_Service SHALL return a non-empty list of `Measure` objects.
3. THE Weather_Data_Service SHALL read each resource from the URL published in the Downloads section of the Weather_Dataset.
4. THE Weather_Data_Service SHALL NOT use the Legacy_Host.
5. THE Weather_Data_Service SHALL read the XML resource of the Weather_Dataset in the Current_Xml_Format.
6. THE Weather_Data_Service SHALL NOT provide a method that reads TXT resources, because the Weather_Dataset no longer publishes a TXT resource.
7. WHEN the Weather_Data_Service parses the offline fixtures `horario.csv` and `horario.xml`, THE Weather_Data_Service SHALL return the same `Measure` values as before the update.
8. IF the download or parsing of a Weather_Dataset resource fails, THEN THE Weather_Data_Service SHALL throw an `OpenDataServiceException`.

### Requirement 8: Datos meteorológicos en tiempo real

**User Story:** Como usuario de la librería, quiero obtener los datos meteorológicos en tiempo real publicados en el conjunto 300392, para consumir las mediciones actuales de las estaciones meteorológicas.

#### Acceptance Criteria

1. WHEN the Weather_Data_Service reads the CSV resource of the Weather_Realtime_Dataset, THE Weather_Data_Service SHALL return a non-empty list of `Measure` objects.
2. WHEN the Weather_Data_Service reads the XML resource of the Weather_Realtime_Dataset, THE Weather_Data_Service SHALL return a non-empty list of `Measure` objects.
3. THE Weather_Data_Service SHALL read each resource from the URL published in the Downloads section of the Weather_Realtime_Dataset.
4. THE Weather_Data_Service SHALL interpret the records of the Weather_Realtime_Dataset and of the Weather_Dataset with the same layout, because the Official_Docs of both datasets are identical.
5. IF the download or parsing of a Weather_Realtime_Dataset resource fails, THEN THE Weather_Data_Service SHALL throw an `OpenDataServiceException`.

### Requirement 9: Calidad del aire en tiempo real acumulado

**User Story:** Como usuario de la librería, quiero obtener los datos de calidad del aire acumulados de los últimos 30 días, para analizar la evolución reciente sin descargar datos históricos.

#### Acceptance Criteria

1. WHEN the Air_Quality_Data_Service reads the CSV resource of the Air_Quality_Accumulated_Dataset, THE Air_Quality_Data_Service SHALL return a non-empty list of `Measure` objects.
2. WHEN the Air_Quality_Data_Service reads the XML resource of the Air_Quality_Accumulated_Dataset, THE Air_Quality_Data_Service SHALL return a non-empty list of `Measure` objects.
3. THE Air_Quality_Data_Service SHALL read each resource from the URL published in the Downloads section of the Air_Quality_Accumulated_Dataset.
4. THE Air_Quality_Data_Service SHALL interpret the records of the Air_Quality_Accumulated_Dataset with the same layout as the records of the Air_Quality_Dataset.
5. IF the download or parsing of an Air_Quality_Accumulated_Dataset resource fails, THEN THE Air_Quality_Data_Service SHALL throw an `OpenDataServiceException`.

### Requirement 10: Episodios de contaminación por dióxido de nitrógeno

**User Story:** Como usuario de la librería, quiero obtener los episodios de alta contaminación por dióxido de nitrógeno, para conocer las medidas del protocolo aplicadas en cada periodo.

#### Acceptance Criteria

1. WHEN the Episode_Service reads the No2_Episodes_Dataset, THE Episode_Service SHALL return one `Episode` for each data line of the CSV resource.
2. THE Episode_Service SHALL read the No2_Episodes_Dataset as CSV in ISO-8859-1 encoding with the semicolon as field separator, skipping the header line.
3. THE Episode_Service SHALL read the No2_Episodes_Dataset from the URL published in that dataset.
4. WHEN the Episode_Service parses a line of the No2_Episodes_Dataset, THE Episode_Service SHALL fill the start date, start time, end date, end time, episode number, scenario, measure and geographic scope of the `Episode` from the first eight fields of the line.
5. WHEN the Episode_Service parses a line of the No2_Episodes_Dataset, THE Episode_Service SHALL fill the categories A, B, C, ECO and CERO of the `Episode` from fields nine to thirteen, where the value `1` means the restriction applies to that category and an empty value means it does not.
6. WHEN the Episode_Service parses a date or a time of an episode line, THE Episode_Service SHALL accept dates in the format `dd/MM/yyyy` and times in the format `H:mm` or `HH:mm` in Madrid_Time.
7. THE Episode_Service SHALL keep the scenario of a No2_Episodes_Dataset line as text, because the documented values are `1`, `2`, `3`, `4` and `ALERTA`.
8. IF a line of the resource cannot be parsed, THEN THE Episode_Service SHALL log the error and continue with the next line.
9. IF the download of the No2_Episodes_Dataset fails, THEN THE Episode_Service SHALL throw an `OpenDataServiceException`.

### Requirement 11: Episodios de contaminación por ozono

**User Story:** Como usuario de la librería, quiero obtener los episodios de alta contaminación por ozono, para conocer las medidas del protocolo aplicadas en cada periodo.

#### Acceptance Criteria

1. WHEN the Episode_Service reads the Ozone_Episodes_Dataset, THE Episode_Service SHALL return one `Episode` for each data line of the CSV resource.
2. THE Episode_Service SHALL read the Ozone_Episodes_Dataset as CSV in ISO-8859-1 encoding with the semicolon as field separator, skipping the header line.
3. THE Episode_Service SHALL read the Ozone_Episodes_Dataset from the URL published in that dataset.
4. WHEN the Episode_Service parses a line of the Ozone_Episodes_Dataset, THE Episode_Service SHALL fill the start date, start time, end date, end time, episode number, protocol, scenario and measure of the `Episode` from the eight fields of the published file, which add the field `PROTOCOLO` to the seven fields of the Official_Docs.
5. WHERE a line of the Ozone_Episodes_Dataset has seven fields, THE Episode_Service SHALL fill the `Episode` from the seven fields documented in the Official_Docs and leave the protocol empty.
6. WHEN the Episode_Service parses a line of the Ozone_Episodes_Dataset, THE Episode_Service SHALL leave the geographic scope and the environmental categories of the `Episode` empty.
7. THE Episode_Service SHALL keep the scenario of an Ozone_Episodes_Dataset line as text, because the documented values are `INFORMACIÓN A LA POBLACIÓN` and `ALERTA`.
8. IF a line of the resource cannot be parsed, THEN THE Episode_Service SHALL log the error and continue with the next line.
9. IF the download of the Ozone_Episodes_Dataset fails, THEN THE Episode_Service SHALL throw an `OpenDataServiceException`.

### Requirement 12: Interpretación de las mediciones según la documentación oficial

**User Story:** Como usuario de la librería, quiero que las mediciones se interpreten como indica el Ayuntamiento, para no usar datos no validados ni con la hora incorrecta.

#### Acceptance Criteria

1. WHEN a record of air quality or weather data has a Validation_Code equal to `V`, THE Air_Quality_Data_Service and THE Weather_Data_Service SHALL set the `Measure` status to valid.
2. IF a record of air quality or weather data has a Validation_Code different from `V`, THEN THE Air_Quality_Data_Service and THE Weather_Data_Service SHALL set the `Measure` status to not valid.
3. WHEN a record of hourly data has 24 value and Validation_Code pairs, THE Air_Quality_Data_Service and THE Weather_Data_Service SHALL create the `Measure` of the pair number N (from 1 to 24) for hour N of the record date in Madrid_Time.
4. THE Air_Quality_Data_Service and THE Weather_Data_Service SHALL express the date and time of each `Measure` in Madrid_Time.
5. THE `Magnitude` enum SHALL contain every magnitude code listed in the annex of magnitudes of the Official_Docs for air quality, including code `431` (Metaparaxileno, MPX, mg/m3).
6. THE `Magnitude` enum SHALL contain every weather parameter code listed in the annex of parameters of the Official_Docs for weather, that is 80, 81, 82, 83, 86, 87, 88 and 89.
7. THE `Technique` enum SHALL contain every technique code listed in the Official_Docs, that is 06, 08, 38, 47, 48, 59 and 98.
8. THE Air_Quality_Data_Service and THE Weather_Data_Service SHALL take the station and the magnitude of a record from the fields province, municipality, station and magnitude, and SHALL NOT require the sampling point field, because it is empty or absent in weather records.
9. WHEN a CSV file starts with a UTF-8 byte order mark, THE Air_Quality_Data_Service and THE Weather_Data_Service SHALL read the file without error.
10. WHEN a CSV or XML record contains a decimal value written with a point (for example `0.5`), THE Air_Quality_Data_Service and THE Weather_Data_Service SHALL create a `Measure` with that numeric value.

### Requirement 13: Pruebas sin red para los datos nuevos

**User Story:** Como mantenedor, quiero pruebas que no dependan de la red para los servicios nuevos y ampliados, para detectar regresiones sin depender del estado del portal.

#### Acceptance Criteria

1. THE Episode_Service SHALL have Offline_Tests that parse a CSV fixture in `src/test/resources` for each of the No2_Episodes_Dataset and the Ozone_Episodes_Dataset, based on the field layout of the Official_Docs.
2. THE Air_Quality_Data_Service SHALL have Offline_Tests that parse a CSV fixture and a Current_Xml_Format fixture of the Air_Quality_Accumulated_Dataset.
3. THE Weather_Data_Service SHALL have Offline_Tests that parse a CSV fixture and a Current_Xml_Format fixture of the Weather_Realtime_Dataset.
4. THE Air_Quality_Data_Service and THE Weather_Data_Service SHALL have an Offline_Test with a record that contains a Validation_Code different from `V`.
5. WHEN `mvn test` runs, THE Build SHALL pass the new Offline_Tests.

### Requirement 14: Consumo de energía en edificios municipales

**User Story:** Como usuario de la librería, quiero obtener el consumo mensual de energía de los edificios municipales, para analizar el consumo por edificio, distrito y tipo de energía.

#### Acceptance Criteria

1. WHEN the Energy_Service reads the Energy_Dataset, THE Energy_Service SHALL return one `EnergyConsumption` for each data line of the CSV resource that has a valid year, month and building identifier.
2. THE Energy_Service SHALL read the CSV resource from the URL published in the Downloads section of the Energy_Dataset.
3. THE Energy_Service SHALL read the Energy_Dataset as CSV in UTF-8 encoding, with the semicolon as field separator, skipping the header line and accepting a leading byte order mark.
4. WHEN the Energy_Service parses a line, THE Energy_Service SHALL fill the year and month, the building identifier, the building type, the building name, the address, the district name and code, the neighbourhood name and code, the UTM coordinates X and Y, the longitude, the latitude, the sensor, the sensor type, the energy class, the sensor group, the unit and the consumption of the `EnergyConsumption` from the 20 fields of the line, in the order of the Official_Docs.
5. WHEN a quoted field of a line contains line breaks, THE Energy_Service SHALL read the line as a single record.
6. WHEN a coordinate or the consumption is written with a decimal point, THE Energy_Service SHALL store it as a `Double`.
7. WHEN the consumption is negative, THE Energy_Service SHALL keep the negative value.
8. IF the consumption field is empty, THEN THE Energy_Service SHALL keep the `EnergyConsumption` with an empty consumption.
9. IF a coordinate field is empty, THEN THE Energy_Service SHALL keep the `EnergyConsumption` with that coordinate empty.
10. WHEN the sensor type, the energy class or the unit differs from a documented value only in letter case (for example `EXTERNO` or `kVArh`), THE Energy_Service SHALL map it to the same Energy_Enums constant as the documented value.
11. IF the sensor type, the energy class or the unit is not a documented value (for example the unit `0`), THEN THE Energy_Service SHALL log a warning, keep the `EnergyConsumption` and leave that field empty.
12. THE Energy_Service SHALL keep the building type and the sensor group as text, because the published values include variants that the Official_Docs do not list (for example `Centros Mixtos` and `#N/D`).
13. IF the year, the month or the building identifier of a line cannot be parsed, or the line has fewer than 20 fields, THEN THE Energy_Service SHALL log the error and continue with the next line.
14. IF the download or parsing of the Energy_Dataset fails, THEN THE Energy_Service SHALL throw an `OpenDataServiceException`.

### Requirement 15: Pruebas sin red del consumo de energía

**User Story:** Como mantenedor, quiero pruebas sin red del consumo de energía, para detectar regresiones sin depender del portal.

#### Acceptance Criteria

1. THE Energy_Service SHALL have Offline_Tests that parse a CSV fixture in `src/test/resources` with a leading byte order mark.
2. THE CSV fixture of the Energy_Service SHALL include a line with a line break inside a quoted address, a line with `EXTERNO` and `kVArh`, a line with an empty consumption, a line with the building type `#N/D` and a line with the unit `0`.
3. WHEN `mvn test` runs, THE Build SHALL pass the Offline_Tests of the Energy_Service.

### Requirement 16: Dependencias mínimas de la librería

**User Story:** Como desarrollador que usa la librería en otros proyectos, quiero que arrastre las mínimas dependencias, para evitar conflictos de versiones en mi proyecto.

#### Acceptance Criteria

1. THE POM SHALL declare `slf4j-api` as the only Dependency with compile or runtime scope, apart from Lombok with scope `provided`.
2. THE POM SHALL NOT declare `opencsv`, `commons-io`, `jakarta.xml.bind-api`, `jaxb-impl`, `jackson-databind`, `jackson-datatype-jsr310`, `jackson-databind-nullable` or `jakarta.annotation-api` with compile or runtime scope outside the profile `generate-openapi`.
3. WHERE `opencsv` is declared, THE POM SHALL give it test scope.
4. WHERE the profile `generate-openapi` is active, THE POM SHALL declare `jackson-databind`, `jackson-datatype-jsr310`, `jackson-databind-nullable` and `jakarta.annotation-api` as dependencies of the generated client.
5. WHERE the profile `generate-openapi` is active, WHEN `mvn -Pgenerate-openapi compile` runs, THE Build SHALL finish successfully.
6. THE main source code SHALL import only classes of the JDK, SLF4J, Lombok annotations and its own packages.

### Requirement 17: Lector CSV propio

**User Story:** Como mantenedor, quiero leer los CSV con clases del JDK, para no depender de `opencsv` ni de sus cinco dependencias transitivas.

#### Acceptance Criteria

1. WHEN the Csv_Reader reads a record, THE Csv_Reader SHALL split the record into fields with the configured separator character.
2. WHEN a field is enclosed in double quotes, THE Csv_Reader SHALL keep the separator characters and the line breaks inside the quotes as part of the field.
3. WHEN a quoted field contains two consecutive double quotes, THE Csv_Reader SHALL return a single double quote in the field.
4. THE Csv_Reader SHALL accept CRLF, LF and CR as record terminators.
5. WHEN the text starts with the character U+FEFF, THE Csv_Reader SHALL ignore that character.
6. WHEN a record is an empty line, THE Csv_Reader SHALL return a record with a single empty field.
7. IF a quoted field is not closed at the end of the text, THEN THE Csv_Reader SHALL throw an `IOException`.
8. THE Csv_Reader SHALL return the same records as `opencsv` for any text that `opencsv` writes with a separator and the standard double quote character.
9. THE Csv_Reader SHALL return the records one at a time, without loading the whole text in memory.

### Requirement 18: Lector XML propio con StAX

**User Story:** Como mantenedor, quiero leer los XML de mediciones con StAX, para no depender de JAXB, que el JDK no incluye desde Java 11.

#### Acceptance Criteria

1. WHEN the Xml_Record_Reader reads XML in the Current_Xml_Format or in the Legacy_Xml_Format, THE Xml_Record_Reader SHALL return one `String[]` of 56 positions for each `record` or `Dato_Horario` element, in the order PROVINCIA, MUNICIPIO, ESTACION, MAGNITUD, PUNTO_MUESTREO, ANO, MES, DIA, H01, V01 to H24, V24.
2. IF a field element is missing in a record, THEN THE Xml_Record_Reader SHALL return an empty string at its position.
3. THE Xml_Record_Reader SHALL match the element names without distinguishing letter case or namespace.
4. THE Xml_Record_Reader SHALL ignore the elements that are outside the `record` and `Dato_Horario` elements, such as `page`, `status` and `first`.
5. THE Xml_Record_Reader SHALL ignore the `Dato_Diario` elements.
6. THE Xml_Record_Reader SHALL NOT process document type declarations or external entities.
7. IF the XML is not well formed, THEN THE Xml_Record_Reader SHALL throw an exception that the services report as an `OpenDataServiceException`.
8. THE Xml_Record_Reader SHALL return the records one at a time, without building the whole document in memory.

### Requirement 19: Resolución de URLs con package_show

**User Story:** Como mantenedor, quiero que la librería descubra la URL de cada recurso con la API CKAN del portal, para que no se rompa cuando el portal cambie de host o de nombre de fichero.

#### Acceptance Criteria

1. WHEN a service needs the download URL of a resource, THE service SHALL call `package_show` of the Ckan_Api with the identifier of the dataset.
2. THE Resource_Url_Resolver SHALL return the `url` of the first resource of the dataset whose `format` equals the requested format (CSV or XML) ignoring letter case, and whose `url` is not empty.
3. THE Resource_Url_Resolver SHALL NOT use the position, the `id` or the `name` of a resource to choose it.
4. THE Resource_Url_Resolver SHALL call the Ckan_Api once for each dataset and format during the life of a service instance.
5. IF the HTTP status is not 200, the response is not well formed JSON, `success` is not `true` or the dataset has no resource of the requested format, THEN THE Resource_Url_Resolver SHALL throw an `OpenDataServiceException` that names the dataset and the format.
6. THE Json_Parser SHALL read the response using only classes of the JDK, and SHALL return the same tree for any valid JSON document, including escaped characters and `\uXXXX` sequences.
7. THE services SHALL read the resource from the resolved URL whatever its host is (`ciudadesabiertas.madrid.es`, `airedemadrid.madrid.es` or `datos.madrid.es`).
8. THE base URL of `package_show` SHALL be replaceable in Offline_Tests, so that the tests run against a local server with fixtures.
9. THE Air_Quality_Data_Service, THE Weather_Data_Service, THE Episode_Service and THE Energy_Service SHALL NOT contain a fixed download URL of any resource, only the identifier of its dataset.

### Requirement 20: Lectura de recursos paginados

**User Story:** Como usuario de la librería, quiero recibir todos los registros de un recurso paginado, para no trabajar con datos recortados cuando el recurso supera el tamaño de página.

#### Acceptance Criteria

1. WHEN the response of a resource includes the header `totalRecords`, THE service SHALL request the following pages with the parameter `page` and the same other query parameters until the sum of the `pageRecords` values equals `totalRecords`.
2. THE service SHALL return the records of all pages concatenated in page order, skipping the header line of each CSV page.
3. IF a page reports `pageRecords` equal to 0 before the total is reached, or the final sum differs from `totalRecords`, or more than 1000 pages are needed, THEN THE service SHALL throw an `OpenDataServiceException`.
4. WHERE the response does not include the header `totalRecords`, THE service SHALL return the records of that single response.
5. THE service SHALL count the records with the header values and not with the number of lines of the CSV, because a quoted field can contain line breaks.
6. WHEN the service reads the Air_Quality_Accumulated_Dataset or the Weather_Dataset live, THE returned `Measure` list SHALL contain the records of all pages.