package org.opendata.madrid.enums;

import lombok.Getter;

public enum SensorType {

	EXTERNAL("Externo"),
	PROCESSED("Procesado"),
	TELEMETRY("telemedida");

	@Getter
	private final String code;

	private SensorType(String code) {
		this.code = code;
	}

	public static SensorType getByCode(String code) {
		for (SensorType t : SensorType.values()) {
			if (t.code.equalsIgnoreCase(code)) {
				return t;
			}
		}
		throw new IllegalArgumentException("sensor type with code " + code + " not exists");
	}
}
