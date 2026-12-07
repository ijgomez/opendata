package org.opendata.madrid.domain;

import java.time.YearMonth;

import org.opendata.madrid.enums.EnergyClass;
import org.opendata.madrid.enums.EnergyUnit;
import org.opendata.madrid.enums.SensorType;

import lombok.Data;

@Data
public class EnergyConsumption {

	private YearMonth period;

	private Integer buildingId;

	private String buildingType;

	private String buildingName;

	private String address;

	private String districtName;

	private Integer districtCode;

	private String neighbourhoodName;

	private Integer neighbourhoodCode;

	private Double utmX;

	private Double utmY;

	private Double longitude;

	private Double latitude;

	private String sensor;

	private SensorType sensorType;

	private EnergyClass energyClass;

	private String sensorGroup;

	private EnergyUnit unit;

	private Double consumption;

}
