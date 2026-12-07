package org.opendata.madrid.enums;

import lombok.Getter;

public enum EnergyClass {

	ACTIVE("Energía activa"),
	REACTIVE("Energía reactiva"),
	GAS("Gas");

	@Getter
	private final String code;

	private EnergyClass(String code) {
		this.code = code;
	}

	public static EnergyClass getByCode(String code) {
		for (EnergyClass e : EnergyClass.values()) {
			if (e.code.equalsIgnoreCase(code)) {
				return e;
			}
		}
		throw new IllegalArgumentException("energy class with code " + code + " not exists");
	}
}
