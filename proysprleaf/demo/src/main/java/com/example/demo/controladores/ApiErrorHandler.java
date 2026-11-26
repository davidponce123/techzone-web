package com.example.demo.controladores;

import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.dao.DataIntegrityViolationException;

@RestControllerAdvice(assignableTypes = {CompraController.class, ProductoApiController.class, ContactoController.class})
public class ApiErrorHandler {
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<?> invalido(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", ex.getMessage()));
    }
    @ExceptionHandler(SecurityException.class)
    public ResponseEntity<?> prohibido(SecurityException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("ok", false, "mensaje", ex.getMessage()));
    }
    @ExceptionHandler({PessimisticLockingFailureException.class, DataIntegrityViolationException.class})
    public ResponseEntity<?> concurrencia(Exception ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("ok", false, "mensaje", "No se pudo confirmar la operación; actualiza e intenta nuevamente."));
    }
}
