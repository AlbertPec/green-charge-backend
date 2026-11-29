package io.github.albertpec.greencharge.charger.exception;

import io.github.albertpec.greencharge.common.error.ApiException;
import org.springframework.http.HttpStatus;

public class ChargerNotFoundException extends ApiException {

    public ChargerNotFoundException(Long chargerId) {
        super(HttpStatus.NOT_FOUND, "CHARGER_NOT_FOUND", "Charger " + chargerId + " not found");
    }
}