package com.boop.exception;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

class BoopApplicationExceptionHandlerTest {

    private final BoopApplicationExceptionHandler handler = new BoopApplicationExceptionHandler();

    @Test
    void mapsNotFoundTo404() {
        ResponseEntity<HttpErrorInfo> response =
                handler.handleNotFoundExceptions(new BoopNotFoundException("missing"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getStatus()).isEqualTo(404);
        assertThat(response.getBody().getError()).isEqualTo("Not Found");
    }
}
