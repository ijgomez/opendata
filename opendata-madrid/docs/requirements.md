# Requisitos: actualización de dependencias y nuevos conjuntos de datos

Resumen de los requisitos de la especificación `update-dependencies` (`.kiro/specs/update-dependencies/requirements.md`). El texto completo, los términos del glosario y los criterios en inglés están en esa especificación. Los requisitos 19 y 20 se incluyen porque los casos de prueba de [test-cases.md](test-cases.md) también los cubren.

Los criterios se numeran como `<requisito>.<criterio>` (por ejemplo, 12.9).

## Alcance

- Actualizar dependencias y plugins del `pom.xml` del módulo `opendata-madrid` a su última versión estable compatible con Java 25. La versión del proyecto sigue en `2.0-SNAPSHOT`.
- Reducir las dependencias en tiempo de ejecución a `slf4j-api`, con lectores propios de CSV, XML y JSON basados en el JDK.
- Leer los conjuntos de calidad del aire y meteorología (tiempo real y acumulado), los episodios de NO2 y ozono, y el consumo de energía en edificios municipales.
- Quedan fuera de alcance el formato TXT y el recurso JSON de los conjuntos de aire y meteorología.

---

## Requisito 1: Versiones actualizadas

**Historia de usuario:** Como mantenedor de la librería, quiero que cada dependencia y plugin del POM use su última versión estable compatible, para recibir correcciones de errores y de seguridad.

**Criterios de aceptación**

1. Cada dependencia declara la última versión estable compatible.
2. Cada plugin declara la última versión estable compatible.
3. Solo se declaran versiones estables (ni SNAPSHOT, alpha, beta, milestone ni release candidate).
4. La versión del proyecto sigue siendo `2.0-SNAPSHOT`.
5. Con el perfil `generate-openapi` activo, el `openapi-generator-maven-plugin` usa la última versión compatible.

## Requisito 2: Coherencia entre familias

**Historia de usuario:** Como mantenedor, quiero que las versiones de la familia Jackson sean coherentes entre sí, para evitar conflictos al compilar el cliente OpenAPI.

**Criterios de aceptación**

1. `jackson-databind` y `jackson-datatype-jsr310` declaran la misma versión.
2. Una versión compartida por varios artefactos se define en una única propiedad.

## Requisito 3: Build y pruebas

**Historia de usuario:** Como mantenedor, quiero que el build siga funcionando tras la actualización, para no romper a los consumidores de la librería.

**Criterios de aceptación**

1. `mvn clean package -DskipTests` termina con éxito.
2. `mvn test` pasa todas las pruebas sin red.
3. `mvn -Pgenerate-openapi generate-sources` termina con éxito.
4. El build compila con `maven.compiler.release` 25.
5. Lombok sigue configurado como procesador de anotaciones con la misma versión que la dependencia `provided`.

## Requisito 4: API pública estable

**Historia de usuario:** Como usuario de la librería, quiero que la API pública no cambie, para no tener que modificar mi código.

**Criterios de aceptación**

1. Se mantienen nombres de clase, firmas de método y paquetes, salvo `readRealTimeTxtData` de los servicios de aire y meteorología, las clases JAXB `Datos`, `DatoHorario` y `DatoDiario`, y `ObjectHelper`, que se eliminan.
2. Si una versión nueva exige un cambio de código para compilar, se aplica el cambio mínimo que conserve el comportamiento.
3. Si la última versión compatible rompe el build y no hay arreglo en el código, el POM conserva la versión estable más reciente que pase las pruebas sin red.

## Requisito 5: Trazabilidad

**Historia de usuario:** Como mantenedor, quiero un registro claro de lo que cambió, para poder revisarlo y revertirlo.

**Criterios de aceptación**

1. El informe de cambios lista cada dependencia o plugin modificado con su versión anterior y la nueva.
2. Si una versión queda por debajo de la última, el informe indica el motivo.
3. Los directorios `target/`, `.idea/`, `.settings/` y los ficheros `.classpath`, `.project` y `.factorypath` no se modifican.
4. Los ficheros de `.kiro/steering` reflejan las versiones actualizadas.

## Requisito 6: Datos de calidad del aire en tiempo real

**Historia de usuario:** Como usuario de la librería, quiero seguir obteniendo los datos de calidad del aire en tiempo real, para consumir las mediciones actuales de las estaciones de Madrid.

**Criterios de aceptación**

1. Leer el CSV del conjunto 212531 devuelve una lista no vacía de `Measure`.
2. Leer el XML del conjunto 212531 devuelve una lista no vacía de `Measure`.
3. Cada recurso se lee de la URL publicada en la sección de descargas del conjunto.
4. El servicio no usa el host `www.mambiente.madrid.es`.
5. El XML se lee en el formato actual (`Result` y `record`).
6. No existe un método de lectura de TXT.
7. Las fixtures `horario.csv` y `horario.xml` producen las mismas mediciones que antes de la actualización.
8. Un fallo de descarga o de análisis lanza `OpenDataServiceException`.

## Requisito 7: Datos meteorológicos en tiempo real acumulado

**Historia de usuario:** Como usuario de la librería, quiero obtener los datos meteorológicos en tiempo real acumulado, para consumir las mediciones recientes de las estaciones meteorológicas de Madrid.

**Criterios de aceptación**

1. Leer el CSV del conjunto 300754 devuelve una lista no vacía de `Measure`.
2. Leer el XML del conjunto 300754 devuelve una lista no vacía de `Measure`.
3. Cada recurso se lee de la URL publicada en la sección de descargas.
4. El servicio no usa el host `www.mambiente.madrid.es`.
5. El XML se lee en el formato actual.
6. No existe un método de lectura de TXT.
7. Las fixtures `horario.csv` y `horario.xml` producen las mismas mediciones que antes de la actualización.
8. Un fallo de descarga o de análisis lanza `OpenDataServiceException`.

## Requisito 8: Datos meteorológicos en tiempo real

**Historia de usuario:** Como usuario de la librería, quiero obtener los datos meteorológicos en tiempo real del conjunto 300392, para consumir las mediciones actuales de las estaciones meteorológicas.

**Criterios de aceptación**

1. Leer el CSV del conjunto 300392 devuelve una lista no vacía de `Measure`.
2. Leer el XML del conjunto 300392 devuelve una lista no vacía de `Measure`.
3. Cada recurso se lee de la URL publicada en la sección de descargas.
4. Los registros de los conjuntos 300392 y 300754 se interpretan con el mismo diseño.
5. Un fallo de descarga o de análisis lanza `OpenDataServiceException`.

## Requisito 9: Calidad del aire en tiempo real acumulado

**Historia de usuario:** Como usuario de la librería, quiero obtener los datos de calidad del aire acumulados de los últimos 30 días, para analizar la evolución reciente sin descargar datos históricos.

**Criterios de aceptación**

1. Leer el CSV del conjunto 300755 devuelve una lista no vacía de `Measure`.
2. Leer el XML del conjunto 300755 devuelve una lista no vacía de `Measure`.
3. Cada recurso se lee de la URL publicada en la sección de descargas.
4. Los registros se interpretan con el mismo diseño que los del conjunto 212531.
5. Un fallo de descarga o de análisis lanza `OpenDataServiceException`.

## Requisito 10: Episodios de contaminación por dióxido de nitrógeno

**Historia de usuario:** Como usuario de la librería, quiero obtener los episodios de alta contaminación por dióxido de nitrógeno, para conocer las medidas del protocolo aplicadas en cada periodo.

**Criterios de aceptación**

1. Se devuelve un `Episode` por cada línea de datos del CSV.
2. El CSV se lee en ISO-8859-1, con `;` como separador y sin la línea de cabecera.
3. El recurso se lee de la URL publicada en el conjunto 300403.
4. Los ocho primeros campos rellenan fecha y hora de inicio y fin, número de episodio, escenario, medida y ámbito geográfico.
5. Los campos 9 a 13 rellenan las categorías A, B, C, ECO y CERO (`1` aplica, vacío no aplica).
6. Las fechas usan `dd/MM/yyyy` y las horas `H:mm` o `HH:mm`, en hora de Madrid.
7. El escenario se conserva como texto (`1`, `2`, `3`, `4`, `ALERTA`).
8. Una línea que no se puede analizar se registra como error y se pasa a la siguiente.
9. Un fallo de descarga lanza `OpenDataServiceException`.

## Requisito 11: Episodios de contaminación por ozono

**Historia de usuario:** Como usuario de la librería, quiero obtener los episodios de alta contaminación por ozono, para conocer las medidas del protocolo aplicadas en cada periodo.

**Criterios de aceptación**

1. Se devuelve un `Episode` por cada línea de datos del CSV.
2. El CSV se lee en ISO-8859-1, con `;` como separador y sin la línea de cabecera.
3. El recurso se lee de la URL publicada en el conjunto 300402.
4. Los ocho campos publicados (con `PROTOCOLO`) rellenan fechas, horas, episodio, protocolo, escenario y medida.
5. Una línea de siete campos se interpreta según la documentación y deja el protocolo vacío.
6. El ámbito geográfico y las categorías ambientales quedan vacíos.
7. El escenario se conserva como texto (`INFORMACIÓN A LA POBLACIÓN`, `ALERTA`).
8. Una línea que no se puede analizar se registra como error y se pasa a la siguiente.
9. Un fallo de descarga lanza `OpenDataServiceException`.

## Requisito 12: Interpretación de las mediciones según la documentación oficial

**Historia de usuario:** Como usuario de la librería, quiero que las mediciones se interpreten como indica el Ayuntamiento, para no usar datos no validados ni con la hora incorrecta.

**Criterios de aceptación**

1. Un código de validación `V` produce una medición con estado válido.
2. Cualquier otro código produce una medición con estado no válido.
3. El par valor y código número N (1 a 24) produce la medición de la hora N de la fecha del registro, en hora de Madrid.
4. La fecha y la hora de cada medición se expresan en hora de Madrid.
5. `Magnitude` contiene todos los códigos de magnitud de calidad del aire de la documentación, incluido el 431 (Metaparaxileno).
6. `Magnitude` contiene los parámetros meteorológicos 80, 81, 82, 83, 86, 87, 88 y 89.
7. `Technique` contiene los códigos 06, 08, 38, 47, 48, 59 y 98.
8. La estación y la magnitud salen de provincia, municipio, estación y magnitud. El punto de muestreo no es obligatorio.
9. Un CSV que empieza con BOM UTF-8 se lee sin error.
10. Un valor decimal con punto (por ejemplo `0.5`) produce una medición con ese valor numérico.

## Requisito 13: Pruebas sin red para los datos nuevos

**Historia de usuario:** Como mantenedor, quiero pruebas que no dependan de la red para los servicios nuevos y ampliados, para detectar regresiones sin depender del estado del portal.

**Criterios de aceptación**

1. Hay pruebas sin red de los episodios de NO2 y ozono con fixtures CSV.
2. Hay pruebas sin red de la calidad del aire acumulada con fixtures CSV y XML.
3. Hay pruebas sin red de la meteorología en tiempo real con fixtures CSV y XML.
4. Hay una prueba sin red con un registro cuyo código de validación no es `V`.
5. `mvn test` pasa las pruebas nuevas.

## Requisito 14: Consumo de energía en edificios municipales

**Historia de usuario:** Como usuario de la librería, quiero obtener el consumo mensual de energía de los edificios municipales, para analizar el consumo por edificio, distrito y tipo de energía.

**Criterios de aceptación**

1. Se devuelve un `EnergyConsumption` por cada línea con año, mes e identificador de edificio válidos.
2. El CSV se lee de la URL publicada en la sección de descargas.
3. El CSV se lee en UTF-8, con `;`, sin cabecera y aceptando un BOM inicial.
4. Los 20 campos de la línea rellenan el modelo en el orden de la documentación.
5. Un campo entrecomillado con saltos de línea se lee como un solo registro.
6. Coordenadas y consumo con punto decimal se guardan como `Double`.
7. Un consumo negativo se conserva.
8. Un consumo vacío se conserva como vacío.
9. Una coordenada vacía se conserva como vacía.
10. Tipo de sensor, clase de energía y unidad que difieren solo en mayúsculas (`EXTERNO`, `kVArh`) se asignan a la misma constante del enum.
11. Un valor no documentado (por ejemplo la unidad `0`) registra una advertencia, conserva la fila y deja el campo vacío.
12. El tipo de edificio y el grupo del sensor se conservan como texto (`Centros Mixtos`, `#N/D`).
13. Una línea con año, mes o edificio no analizables, o con menos de 20 campos, se registra como error y se omite.
14. Un fallo de descarga o de análisis lanza `OpenDataServiceException`.

## Requisito 15: Pruebas sin red del consumo de energía

**Historia de usuario:** Como mantenedor, quiero pruebas sin red del consumo de energía, para detectar regresiones sin depender del portal.

**Criterios de aceptación**

1. Hay pruebas sin red con una fixture CSV que empieza con BOM.
2. La fixture incluye una dirección con salto de línea, `EXTERNO` y `kVArh`, un consumo vacío, el tipo de edificio `#N/D` y la unidad `0`.
3. `mvn test` pasa estas pruebas.

## Requisito 16: Dependencias mínimas de la librería

**Historia de usuario:** Como desarrollador que usa la librería en otros proyectos, quiero que arrastre las mínimas dependencias, para evitar conflictos de versiones en mi proyecto.

**Criterios de aceptación**

1. `slf4j-api` es la única dependencia de compilación o ejecución, además de Lombok en ámbito `provided`.
2. `opencsv`, `commons-io`, JAXB, Jackson y `jakarta.annotation-api` no se declaran en compilación o ejecución fuera del perfil `generate-openapi`.
3. `opencsv`, si se declara, tiene ámbito `test`.
4. El perfil `generate-openapi` declara `jackson-databind`, `jackson-datatype-jsr310`, `jackson-databind-nullable` y `jakarta.annotation-api`.
5. `mvn -Pgenerate-openapi compile` termina con éxito.
6. El código de `src/main` solo importa clases del JDK, SLF4J, anotaciones de Lombok y paquetes propios.

## Requisito 17: Lector CSV propio

**Historia de usuario:** Como mantenedor, quiero leer los CSV con clases del JDK, para no depender de `opencsv` ni de sus dependencias transitivas.

**Criterios de aceptación**

1. `CsvReader` separa los campos con el separador configurado.
2. Un campo entre comillas conserva separadores y saltos de línea.
3. Dos comillas consecutivas dentro de un campo entrecomillado producen una comilla.
4. Acepta CRLF, LF y CR como terminadores de registro.
5. Ignora el carácter U+FEFF inicial.
6. Una línea vacía produce un registro con un campo vacío.
7. Un campo entrecomillado sin cerrar lanza `IOException`.
8. Devuelve los mismos registros que `opencsv` para cualquier texto que `opencsv` escriba con separador y comilla estándar.
9. Devuelve los registros de uno en uno, sin cargar todo el texto en memoria.

## Requisito 18: Lector XML propio con StAX

**Historia de usuario:** Como mantenedor, quiero leer los XML de mediciones con StAX, para no depender de JAXB, que el JDK no incluye desde Java 11.

**Criterios de aceptación**

1. `XmlRecordReader` devuelve un `String[56]` por cada elemento `record` o `Dato_Horario`, en el orden PROVINCIA, MUNICIPIO, ESTACION, MAGNITUD, PUNTO_MUESTREO, ANO, MES, DIA, H01, V01 a H24, V24.
2. Un campo ausente produce una cadena vacía en su posición.
3. Los nombres de elemento se comparan sin distinguir mayúsculas ni espacio de nombres.
4. Ignora los elementos fuera de `record` y `Dato_Horario` (`page`, `status`, `first`).
5. Ignora los elementos `Dato_Diario`.
6. No procesa declaraciones DOCTYPE ni entidades externas.
7. Un XML mal formado lanza una excepción, que los servicios notifican como `OpenDataServiceException`.
8. Devuelve los registros de uno en uno, sin construir el documento completo en memoria.

## Requisito 19: Resolución de URLs con `package_show`

**Historia de usuario:** Como mantenedor, quiero que la librería descubra la URL de cada recurso con la API CKAN del portal, para que no se rompa cuando el portal cambie de host o de nombre de fichero.

**Criterios de aceptación**

1. Los servicios llaman a `package_show` con el identificador del conjunto.
2. Se devuelve la `url` del primer recurso cuyo `format` coincide (CSV o XML, sin distinguir mayúsculas) y cuya `url` no está vacía.
3. La elección no usa la posición, el `id` ni el `name` del recurso.
4. Hay una sola llamada a la API por conjunto y formato durante la vida de una instancia del servicio.
5. Un estado HTTP distinto de 200, un JSON mal formado, `success` distinto de `true` o un formato inexistente lanzan `OpenDataServiceException` con el conjunto y el formato.
6. `JsonParser` usa solo clases del JDK y devuelve el mismo árbol para cualquier JSON válido, con escapes y secuencias `\uXXXX`.
7. Los servicios leen el recurso de la URL resuelta, sea cual sea su host.
8. La URL base de `package_show` se puede sustituir en las pruebas sin red.
9. Los servicios no contienen URLs de descarga fijas, solo identificadores de conjunto.

## Requisito 20: Lectura de recursos paginados

**Historia de usuario:** Como usuario de la librería, quiero recibir todos los registros de un recurso paginado, para no trabajar con datos recortados cuando el recurso supera el tamaño de página.

**Criterios de aceptación**

1. Si la respuesta incluye la cabecera `totalRecords`, se piden las páginas siguientes con el parámetro `page` hasta que la suma de `pageRecords` iguale `totalRecords`.
2. Los registros de todas las páginas se devuelven concatenados en orden, saltando la cabecera de cada página CSV.
3. Una página con `pageRecords` igual a 0 antes del total, una suma final distinta de `totalRecords` o más de 1000 páginas lanzan `OpenDataServiceException`.
4. Sin la cabecera `totalRecords`, se devuelven los registros de esa única respuesta.
5. Los registros se cuentan con los valores de las cabeceras y no con las líneas del CSV.
6. La lectura real de los conjuntos acumulados de aire y meteorología contiene los registros de todas las páginas.
