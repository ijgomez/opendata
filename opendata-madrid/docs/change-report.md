# Informe de cambios: actualización de dependencias

## Dependencias

| Artefacto | Ámbito | Versión anterior | Versión nueva | Última estable | Motivo si no es la última |
|---|---|---|---|---|---|
| org.slf4j:slf4j-api | runtime | 1.7.36 | 2.0.20 | 2.0.x (2.1.0-alpha1 es alpha) | Se evita una versión alpha. |
| org.slf4j:slf4j-simple | test | 1.7.36 | 2.0.20 | igual que slf4j-api | Mismo motivo; debe coincidir con slf4j-api. |
| org.projectlombok:lombok | provided | 1.18.38 | 1.18.48 | 1.18.48 | - |
| org.junit.jupiter:junit-jupiter | test | 6.0.3 | 6.1.3 | 6.1.3 (6.2.0-M1 es milestone) | Se evita un milestone. |
| net.jqwik:jqwik | test | (no existía) | 1.10.2 | 1.10.2 | - |
| com.opencsv:opencsv | test | 5.12.0 | 5.12.0 | 5.12.0 | Pasa a ser solo de test; el lector propio `CsvReader` lo sustituye en runtime. |
| commons-io:commons-io | runtime | 2.21.0 | eliminada | - | Sustituida por la API estándar de Java. |
| jakarta.xml.bind:jakarta.xml.bind-api | runtime | 3.0.1 | eliminada | - | Sustituida por `XmlRecordReader`. |
| org.glassfish.jaxb:jaxb-impl | runtime | 3.0.2 | eliminada | - | Sustituida por `XmlRecordReader`. |
| com.fasterxml.jackson.core:jackson-databind (perfil generate-openapi) | perfil | 2.21.0 | 2.23.0 | 2.23.0 | - |
| com.fasterxml.jackson.datatype:jackson-datatype-jsr310 (perfil) | perfil | 2.17.1 | 2.23.0 | 2.23.0 | - |
| org.openapitools:jackson-databind-nullable (perfil) | perfil | 0.2.6 | 0.2.13 | 0.2.13 | - |
| jakarta.annotation:jakarta.annotation-api (perfil) | perfil | 2.1.1 | 3.0.0 | 3.0.0 | - |

## Plugins

| Plugin | Versión anterior | Versión nueva | Última estable | Motivo si no es la última |
|---|---|---|---|---|
| maven-compiler-plugin | 3.15.0 | 3.16.0 | 3.16.0 (4.0.0-beta-5 es beta) | Se evita una beta. |
| maven-surefire-plugin | sin declarar (versión por defecto de Maven) | 3.6.1 | 3.6.1 | - |
| openapi-generator-maven-plugin (perfil) | 7.19.0 | 7.28.0 | 7.28.0 | - |

Las últimas versiones se consultaron en Maven Central.

## Otros cambios

- `pom.xml`: la propiedad `excludedGroups` (valor `live`) se referencia desde surefire como `${excludedGroups}`. Los tests live se ejecutan con `mvn test -DexcludedGroups=none -Dgroups=live`. El valor fijo anterior ignoraba la línea de comandos.
- `MadridWeatherStationService`: corrección de un fallo real. El CSV de estaciones tiene ahora 23 columnas (`LONGITUD` y `LATITUD` decimales en los índices 21 y 22). El código leía `line[22]` y `line[23]`, lo que provocaba `ArrayIndexOutOfBounds` y una lista vacía. Ahora lee las dos últimas columnas, así que sigue funcionando con el formato anterior de 24 columnas.
- `.gitignore` de `opendata-madrid`: se añaden `.jqwik-database` y `pom-live.xml`.
- `.kiro/steering/tech.md`: se actualiza el comando de tests live.

## Verificación final

- `https://datos.madrid.es/swagger/openapi.yaml` sigue siendo la API CKAN (`/api/3/action/package_show`, `package_search`, etc.). El cliente generado (`ActivityApi`, `PackagesApi`, `ResourcesApi`...) compila: `mvn -Pgenerate-openapi compile` termina en BUILD SUCCESS.
- `mvn clean package`: BUILD SUCCESS, tests offline sin fallos.
- `mvn dependency:tree -Dscope=runtime`: solo `org.slf4j:slf4j-api:2.0.20`.
- `mvn test -DexcludedGroups=none -Dgroups=live`: 18 tests, 0 fallos, 2 omitidos (omitidos por el propio test `MadridWeatherDataServiceTest`). `MadridWeatherStationServiceTest` pasa.
- `git status`: sin cambios en `target/`, `.idea/`, `.settings/`, `.classpath`, `.project` ni `.factorypath`. `.jqwik-database` queda ignorado.
