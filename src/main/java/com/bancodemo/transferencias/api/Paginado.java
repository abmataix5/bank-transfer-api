package com.bancodemo.transferencias.api;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Schema;

/** Documenta los parámetros de página. El orden no aparece porque la API no deja elegirlo. */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Parameters({
        @Parameter(name = "pagina", in = ParameterIn.QUERY, description = "Número de página, empezando por 0",
                schema = @Schema(type = "integer", defaultValue = "0")),
        @Parameter(name = "tamano", in = ParameterIn.QUERY, description = "Elementos por página, 100 como máximo",
                schema = @Schema(type = "integer", defaultValue = "20"))
})
@interface Paginado {
}
