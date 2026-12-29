package com.bancodemo.transferencias.dto;

import jakarta.validation.constraints.NotBlank;

public record SolicitudInicioSesion(
        @NotBlank(message = "Indica el usuario")
        String usuario,

        @NotBlank(message = "Indica la contraseña")
        String clave) {

    /** El que genera Java incluiría la contraseña, y podría acabar en los registros. */
    @Override
    public String toString() {
        return "SolicitudInicioSesion[datos ocultos]";
    }
}
