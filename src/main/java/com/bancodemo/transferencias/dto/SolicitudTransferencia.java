package com.bancodemo.transferencias.dto;

import java.math.BigDecimal;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record SolicitudTransferencia(
        @NotBlank(message = "Indica la cuenta de origen")
        String origen,

        @NotBlank(message = "Indica la cuenta de destino")
        String destino,

        @Schema(type = "string", example = "25.50")
        @NotNull(message = "Indica el importe")
        @Positive(message = "El importe tiene que ser mayor que cero")
        @Digits(integer = 13, fraction = 2, message = "El importe admite 13 cifras enteras y 2 decimales como máximo")
        BigDecimal importe,

        @Size(max = 140, message = "El concepto admite 140 caracteres como máximo")
        String concepto) {

    public SolicitudTransferencia {
        // Oracle guarda el texto vacío como NULL. Se iguala aquí para responder siempre lo mismo.
        if (concepto != null && concepto.isBlank()) {
            concepto = null;
        }
    }
}
