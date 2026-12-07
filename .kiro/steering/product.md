# Product

`opendata-madrid` is a Java library/client for reading Madrid City Open Data (https://datos.madrid.es). It downloads CSV and XML files and converts them into a simple domain model.

Current data sets:
- Air quality: stations and hourly/daily measures.
- Air quality episodes (NO2 and ozone protocol activations).
- Weather: stations and measures.
- Building energy consumption (monthly).

Core concepts: `Station` (location and metadata), `Measure` (value, validity status, magnitude, unit, hourly or daily type).

Notes:
- Code and identifiers are in English. Raw source fields keep the Spanish names from the source files.
- Some existing comments and POM notes are in Spanish.
- This is a library with no UI and no server.
