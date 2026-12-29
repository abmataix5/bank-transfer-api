package com.bancodemo.transferencias.servicio;

/** Solo se guarda en la auditoría. Al cliente se le responde siempre lo mismo. */
public enum MotivoAccesoDenegado {
    USUARIO_DESCONOCIDO,
    CLAVE_INCORRECTA,
    /** Demasiadas contraseñas incorrectas seguidas. */
    ACCESO_BLOQUEADO
}
