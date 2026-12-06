|MADRID 

三3 

Dirección General de Sostenibilidad y Control Ambiental 

#### **Versión mayo/2024** 

### **ESTRUCTURA DEL CONJUNTO DE DATOS** 

**Nombre del conjunto de datos:** Consumo de energía en edificios municipales. Datos mensuales 

**Descripción:** La información existente en este conjunto de datos proviene de las bases de datos del servicio de seguimiento energético avanzado realizado en el ámbito del Acuerdo Marco de Servicios Energéticos en Instalaciones del Ayuntamiento de Madrid y sus Organismos Autónomos. 

**Unidad responsable:** Subdirección General de Energía y Cambio Climático. Dirección General de Sostenibilidad y Control Ambiental. 

**Frecuencia de actualización:** mensual. 

**Disponibilidad de los datos:** estará disponible sobre el día 10 del mes siguiente a su finalización. 

#### **Estructura del fichero de datos:** 

|**Número**<br>**de**<br>**columna**|**Nombre columna**|**Descripción**|**Valores**<br>**esperados**|
|---|---|---|---|
|1|AÑO|Año al que corresponde el registro|Entero positivo igual<br>o mayor a 2020.|
|2|MES|Mes al que corresponde el<br>registro|Entero positivo entre<br>1 y 12.|
|3|ID|Identificador del edificio|Entero positivo.|
|4|TIPOEDIFICIO|Tipología funcional de edificio<br>municipal|Lista de valores:<br>“Centros<br>administrativos”,<br>“Centros culturales y<br>bibliotecas”, “Centros<br>deportivos”, “Centros<br>escolares”, “Centros|



Última actualización:6/mayo/2024 

Pág. 1 de 3 

Dirección General de Sostenibilidad y Control Ambiental 

# MADRID 

|**Número**<br>**de**<br>**columna**|**Nombre columna**|**Descripción**|**Valores**<br>**esperados**|
|---|---|---|---|
||||mixtos”, “Centros<br>Sociales”, “Otras<br>dependencias”,<br>“Salud”, “Seguridad y<br>emergencias”.|
|5|EDIFICIO|Nombre del edificio|Texto.|
|6|DIRECCIÓN|Dirección postal del edificio|Texto.|
|7|DISTRITO|Nombre del distrito en el que se<br>enclava el edificio o centro<br>municipal.|Lista de valores.<br>Según la<br>denominación oficial<br>del Ayuntamiento<br>existente en el portal<br>de Datos Abiertos.|
|8|CÓDIGO DISTRITO|Código del distrito en el que se<br>enclava el edificio o centro<br>municipal.|Lista de valores.<br>Según la codificación<br>oficial del<br>Ayuntamiento<br>existente en el portal<br>de Datos Abiertos.|
|9|BARRIO|Nombre del barrio en el que se<br>enclava el edificio o centro<br>municipal.|Lista de valores.<br>Según la<br>denominación oficial<br>del Ayuntamiento<br>existente en el portal<br>de Datos Abiertos.|
|10|CÓDIGO BARRIO|Código del barrio en el que se<br>enclava el edificio o centro<br>municipal.|Lista de valores.<br>Según la codificación<br>oficial del<br>Ayuntamiento<br>existente en el portal<br>de Datos Abiertos.|
|11|COORDENADA-X|En formato UTM|Número.|



Última actualización:6/mayo/2024 

Pág. 2 de 3 

三3 

Dirección General de Sostenibilidad y Control Ambiental 

## |MADRID 

|**Número**<br>**de**<br>**columna**|**Nombre columna**|**Descripción**|**Valores**<br>**esperados**|
|---|---|---|---|
|12|COORDENADA-Y|En formato UTM|Número.|
|13|LONGITUD|En grados decimales|Texto. Sistema de<br>referencia ETRS89,<br>con separador<br>decimal punto.|
|14|LATITUD|En grados decimales|Texto. Sistema de<br>referencia ETRS89,<br>con separador<br>decimal punto.|
|15|SENSOR|Nombre del sensor que ha<br>efectuado la medición.|Lista de valores.|
|16|TIPO|Tipo de sensor|Lista de valores:<br>“Externo”,<br>“procesado”,<br>“telemedida”.|
|17|CLASE|Naturaleza de la energía<br>consumida|Lista de valores:<br>“Energía activa”,<br>“Energía reactiva”,<br>“Gas”.|
|18|GRUPO|Agrupación de sensores a los que<br>pertenece el sensor|Lista de valores.|
|19|UNIDADES|Unidad de medida en la que se<br>expresa el consumo|Lista de valores:<br>“kWh” (kilovatios-<br>hora), “kvarh” (kilo<br>voltio-amperio<br>reactivo hora), “m3”<br>(metros cúbicos).|
|20|CONSUMO|Energía consumida|Número.|



Última actualización:6/mayo/2024 

Pág. 3 de 3 

