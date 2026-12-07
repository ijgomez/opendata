package org.opendata.madrid.enums;

import lombok.Getter;

public enum EnergyUnit {

	KWH("kWh"),
	KVARH("kvarh"),
	M3("m3");

	@Getter
	private final String code;

	private EnergyUnit(String code) {
		this.code = code;
	}

	public static EnergyUnit getByCode(String code) {
		for (EnergyUnit u : EnergyUnit.values()) {
			if (u.code.equalsIgnoreCase(code)) {
				return u;
			}
		}
		throw new IllegalArgumentException("energy unit with code " + code + " not exists");
	}
}
