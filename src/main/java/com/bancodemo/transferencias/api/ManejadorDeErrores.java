package com.bancodemo.transferencias.api;

import java.util.Map;
import java.util.TreeMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import com.bancodemo.transferencias.servicio.MotivoRechazo;
import com.bancodemo.transferencias.servicio.RecursoNoEncontradoException;
import com.bancodemo.transferencias.servicio.TransferenciaRechazadaException;

/**
 * Convierte cualquier error en application/problem+json (RFC 9457).
 * Los textos de los errores propios de Spring están en messages.properties.
 */
@RestControllerAdvice
class ManejadorDeErrores extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ManejadorDeErrores.class);

    @ExceptionHandler
    ProblemDetail transferenciaRechazada(TransferenciaRechazadaException ex) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(estadoDe(ex.getMotivo()), ex.getMessage());
        problema.setProperty("codigo", ex.getMotivo());
        return problema;
    }

    @ExceptionHandler
    ProblemDetail recursoNoEncontrado(RecursoNoEncontradoException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler
    ProblemDetail errorInesperado(Exception ex) {
        // El detalle queda en el registro. Al cliente no se le cuenta nada interno.
        LOG.error("Error inesperado", ex);
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.INTERNAL_SERVER_ERROR, "No se ha podido completar la operación");
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Map<String, String> errores = new TreeMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            errores.putIfAbsent(error.getField(), error.getDefaultMessage());
        }
        ProblemDetail problema = ex.getBody();
        problema.setDetail("Hay datos que no son válidos");
        problema.setProperty("errores", errores);
        return handleExceptionInternal(ex, problema, headers, status, request);
    }

    // Sin "default" a propósito: si se añade un motivo y no se decide su código HTTP, el proyecto no compila.
    private static HttpStatus estadoDe(MotivoRechazo motivo) {
        return switch (motivo) {
            case CUENTAS_IGUALES -> HttpStatus.BAD_REQUEST;
            case ORIGEN_NO_ENCONTRADO -> HttpStatus.NOT_FOUND;
            case ORIGEN_BLOQUEADO, DESTINO_NO_DISPONIBLE, SALDO_INSUFICIENTE -> HttpStatus.UNPROCESSABLE_CONTENT;
        };
    }
}
