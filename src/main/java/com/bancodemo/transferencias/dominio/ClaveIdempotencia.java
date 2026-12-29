package com.bancodemo.transferencias.dominio;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

/** Recuerda qué transferencia creó cada petición, para no repetirla si el cliente la envía otra vez. */
@Entity
@Table(name = "claves_idempotencia")
public class ClaveIdempotencia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false, updatable = false)
    private Usuario usuario;

    @Column(nullable = false, updatable = false)
    private UUID clave;

    @Column(nullable = false, updatable = false, length = 32)
    private byte[] huella;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "transferencia_id")
    private Transferencia transferencia;

    /** Lo necesita JPA para reconstruir la entidad. */
    protected ClaveIdempotencia() {
    }

    public ClaveIdempotencia(Usuario usuario, UUID clave, byte[] huella) {
        this.usuario = usuario;
        this.clave = clave;
        this.huella = huella.clone();
    }

    public void asignar(Transferencia transferencia) {
        this.transferencia = transferencia;
    }

    public Long getId() {
        return id;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public UUID getClave() {
        return clave;
    }

    public byte[] getHuella() {
        return huella.clone();
    }

    public Transferencia getTransferencia() {
        return transferencia;
    }
}
