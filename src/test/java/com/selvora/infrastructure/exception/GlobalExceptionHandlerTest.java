package com.selvora.infrastructure.exception;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void handleDataIntegrityViolation_returnsCleanErrorMessage() {
        DataIntegrityViolationException ex = new DataIntegrityViolationException(
                "duplicate key value violates unique constraint \"price_history_asset_date_unique\"");

        Map<String, String> response = handler.handleDataIntegrityViolation(ex);

        assertTrue(response.containsKey("error"));
        assertEquals("A record with these details already exists", response.get("error"));
    }

    @Test
    void handleDataIntegrityViolation_neverLeaksRawConstraintDetails() {
        DataIntegrityViolationException ex = new DataIntegrityViolationException(
                "ERROR: duplicate key value violates unique constraint \"price_history_asset_date_unique\" "
                        + "Detail: Key (asset_id, price_date)=(42, 2026-01-01) already exists.");

        Map<String, String> response = handler.handleDataIntegrityViolation(ex);

        assertTrue(response.get("error").length() < 50);
        assertTrue(!response.get("error").contains("asset_id"));
    }
}
