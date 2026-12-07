package org.opendata.madrid.enums;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.function.Function;

import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.constraints.Size;

/**
 * Feature: update-dependencies, Property 11: Los enums de energía ignoran las mayúsculas.
 *
 * <p><b>Validates: Requirements 14.10</b>
 */
class EnergyEnumPropertyTest {

	private static String mixCase(String text, List<Boolean> upper) {
		StringBuilder sb = new StringBuilder(text.length());
		for (int i = 0; i < text.length(); i++) {
			char c = text.charAt(i);
			sb.append(upper.get(i % upper.size()) ? Character.toUpperCase(c) : Character.toLowerCase(c));
		}
		return sb.toString();
	}

	private static <E extends Enum<E>> void check(E[] values, Function<E, String> code, Function<String, E> lookup,
			List<Boolean> upper) {
		for (E value : values) {
			assertEquals(value, lookup.apply(mixCase(code.apply(value), upper)));
		}
	}

	@Property(tries = 100)
	void caseInsensitive(@ForAll @Size(min = 1, max = 20) List<Boolean> upper) {
		check(SensorType.values(), SensorType::getCode, SensorType::getByCode, upper);
		check(EnergyClass.values(), EnergyClass::getCode, EnergyClass::getByCode, upper);
		check(EnergyUnit.values(), EnergyUnit::getCode, EnergyUnit::getByCode, upper);
	}

	@Property(tries = 100)
	void unknownCodesRejected(@ForAll String text) {
		String candidate = "x-" + text;
		assertThrows(IllegalArgumentException.class, () -> SensorType.getByCode(candidate));
		assertThrows(IllegalArgumentException.class, () -> EnergyClass.getByCode(candidate));
		assertThrows(IllegalArgumentException.class, () -> EnergyUnit.getByCode(candidate));
	}
}
