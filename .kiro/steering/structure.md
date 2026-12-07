# Structure

```
opendata/                      Git root (README, LICENSE)
└── opendata-madrid/           Maven module (pom.xml)
    └── src/
        ├── main/java/org/opendata/madrid/
        │   ├── domain/        Model: Station, Measure, Episode, EnergyConsumption
        │   ├── enums/         Region, Town, Magnitude, Unit, Technique, MeasureType, MeasureStatus, EnergyClass, EnergyUnit, SensorType
        │   ├── exceptions/    OpenDataServiceException
        │   ├── helpers/       CsvReader, XmlRecordReader, JsonParser, DateTimeHelper
        │   └── services/      Download and mapping logic
        ├── main/resources/    opendata.properties (base URL)
        └── test/              Mirrors main packages; resources hold sample CSV/XML/JSON and log4j2.xml
```

## Service layering
`OpenDataService<E>` (generic CSV/XML download via `HttpURLConnection`, uses `Transform<E>`)
→ `MadridOpenDataService<E>` (Madrid-specific mapping: `toMeasures`, `buildStation`, `buildMeasure`)
→ concrete services: `MadridAirQuality{Station,Data,Episode}Service`, `MadridWeather{Station,Data}Service`, `MadridBuildingEnergyDataService`.

## Rules
- New data sets: add a `Madrid<Topic>{Station,Data}Service` extending `MadridOpenDataService`, and a matching test in `src/test/.../services`.
- New coded values (magnitudes, units, towns) go in `enums` with a `getByCode`-style lookup.
- Mapping from source files to `Station`/`Measure` stays in services. Domain classes remain plain `@Data` POJOs.
- Do not edit or commit `target/`, `.idea/`, `.settings/`, `.classpath`, `.project`, `.factorypath`.
