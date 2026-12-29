package com.bancodemo.transferencias.dto;

public record TokenRespuesta(String token, String tipo, long segundosDeValidez) {

    /** El que genera Java incluiría el token, y podría acabar en los registros. */
    @Override
    public String toString() {
        return "TokenRespuesta[datos ocultos]";
    }
}
