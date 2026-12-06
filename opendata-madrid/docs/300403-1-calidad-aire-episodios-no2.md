Dirección General de Sostenibilidad y Control Ambiental Subdirección General de Sostenibilidad Servicio de Calidad del Aire 

MADRID 

## Actualizado a 11 de octubre de 2024 

## **Estructura para el conjunto de datos “Episodios de alta contaminación atmosférica por dióxido de nitrógeno”** 

La información existente en este conjunto de datos se genera manualmente a partir de la aplicación del protocolo existentes en materia de alta contaminación atmosférica por dióxido de nitrógeno. 

La fecha de inicio de esta información es el 10 de diciembre de 2018, día en que se produjo la aprobación, por la Junta de Gobierno de la Ciudad de Madrid, del Protocolo de actuación para episodios de contaminación por dióxido de nitrógeno en la ciudad de Madrid, que introdujo por primera vez la gradación de medidas en función de las categorías ambientales de los vehículos, como se refleja en la estructura del fichero. 

Más información en: <u>Protocolo de actuación para episodios de contaminación por dióxido de nitrógeno</u> 

El formato en el que se puede descargar esta información es **CSV** (separados por punto y coma, para una apertura más fácil desde un estándar de facto como es Microsoft Excel). 

## **La estructura de cada conjunto de datos (en CSV) es la siguiente:** 

**1. FECHA INICIO** : fecha en la que comienza la aplicación de la medida. 

**2. HORA INICIO** : hora en la que comienza la aplicación de la medida. 

**3. FECHA FIN** : fecha en la que termina la aplicación de la medida. 

**4. HORA FIN** : hora en la que termina la aplicación de la medida. 

**5. EPISODIO** : ordinal que identifica el episodio de alta contaminación. 

**6. ESCENARIO** : escenario aplicable de acuerdo con lo previsto en el protocolo de actuación para episodios de contaminación por dióxido de nitrógeno en la ciudad de Madrid. Contempla cinco escenarios (1, 2, 3, 4 y ALERTA), a cada uno de los cuales, a su vez, se asocian varias medidas. 

**7. MEDIDA:** descripción de la medida efectivamente adoptada en virtud del protocolo, con lo valores como “INFORMATIVAS Y RECOMENDACIÓN”, “PROMOCIÓN TRANSPORTE PÚBLICO”, “PROHIBICIÓN ESTACIONAMIENTO”, “RECARGO 100% ESTACIONAMIENTO” “REDUCCIÓN VELOCIDAD A 70 KM/H”, “PROHIBICIÓN CIRCULACIÓN, etc. 

1 

Dirección General de Sostenibilidad y Control Ambiental Subdirección General de Sostenibilidad Servicio de Calidad del Aire 

# MADRID 

urbanismo, medio ambiente y movilidad 

**8. ÁMBITO GEOGRÁFICO** : ámbito geográfico de aplicación de la medida, con valores como “TODA LA CIUDAD”, “M30 Y ACCESOS”, “M30 E INTERIOR M30” o “ZONA SER” 

**9. CATEGORÍA AMBIENTAL A** : se utiliza en combinación con las medidas (campo “MEDIDA”) que supongan restricciones de circulación o estacionamiento (por ejemplo, “PROHIBICIÓN CIRCULACIÓN”). El valor “1” indica que las restricciones indicadas en el campo “MEDIDA” y referidas al “ÁMBITO GEOGRÁFICO” consignado son de aplicación a los vehículos de categoría ambiental “A”, según conste en el <u>registro de vehículos de la Dirección General de Tráfico.</u> 

**10. CATEGORÍA AMBIENTAL B** : se utiliza en combinación con las medidas (campo “MEDIDA”) que supongan restricciones de circulación o estacionamiento (por ejemplo, “PROHIBICIÓN CIRCULACIÓN”). El valor “1” indica que las restricciones indicadas en el campo “MEDIDA” y referidas al “ÁMBITO GEOGRÁFICO” consignado son de aplicación a los vehículos de categoría ambiental “B”, según conste en el <u>registro de vehículos de la Dirección General de Tráfico.</u> 

**11. CATEGORÍA AMBIENTAL C** : se utiliza en combinación con las medidas (campo “MEDIDA”) que supongan restricciones de circulación o estacionamiento (por ejemplo, “PROHIBICIÓN CIRCULACIÓN”). El valor “1” indica que las restricciones indicadas en el campo “MEDIDA” y referidas al “ÁMBITO GEOGRÁFICO” consignado son de aplicación a los vehículos de categoría ambiental “C”, según conste en el <u>registro de vehículos de la Dirección General de Tráfico.</u> 

**12. CATEGORÍA AMBIENTAL ECO** : se utiliza en combinación con las medidas (campo “MEDIDA”) que supongan restricciones de circulación o estacionamiento (por ejemplo, “PROHIBICIÓN CIRCULACIÓN”). El valor “1” indica que las restricciones indicadas en el campo “MEDIDA” y referidas al “ÁMBITO GEOGRÁFICO” consignado son de aplicación a los vehículos de categoría ambiental “ECO”, según conste en el registro de <u>vehículos de la Dirección General de Tráfico.</u> 

**13. CATEGORÍA AMBIENTAL CERO:** se utiliza en combinación con las medidas (campo “MEDIDA”) que supongan restricciones de circulación o estacionamiento (por ejemplo, “PROHIBICIÓN CIRCULACIÓN”). El valor “1” indica que las restricciones indicadas en el campo “MEDIDA” y referidas al “ÁMBITO GEOGRÁFICO” consignado son de aplicación a los vehículos de categoría ambiental “CERO”, según conste en el registro de <u>vehículos de la Dirección General de Tráfico.</u> 

2 

