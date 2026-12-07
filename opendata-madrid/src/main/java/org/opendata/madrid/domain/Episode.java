package org.opendata.madrid.domain;

import java.time.ZonedDateTime;

import lombok.Data;

@Data
public class Episode {

	private ZonedDateTime start;

	private ZonedDateTime end;

	private Integer episode;

	private String protocol;

	private String scenario;

	private String measure;

	private String geographicScope;

	private boolean categoryA;

	private boolean categoryB;

	private boolean categoryC;

	private boolean categoryEco;

	private boolean categoryZero;

}
