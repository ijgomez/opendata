package org.opendata.madrid.exceptions;

import java.io.Serial;

public class OpenDataServiceException extends Exception {

	@Serial
    private static final long serialVersionUID = 7595721071423234467L;

	public OpenDataServiceException(String message) {
		super(message);
	}

	public OpenDataServiceException(String message, Throwable cause) {
		super(message, cause);
	}
}
