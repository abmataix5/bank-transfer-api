package com.bancodemo.transferencias.dominio;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "transferencias")
public class Transferencia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false)
    private UUID identificador;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cuenta_origen_id", nullable = false, updatable = false)
    private Cuenta origen;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cuenta_destino_id", nullable = false, updatable = false)
    private Cuenta destino;

    @Column(nullable = false, updatable = false, precision = 15, scale = 2)
    private BigDecimal importe;

    @Column(updatable = false, length = 140)
    private String concepto;

    @Column(nullable = false, updatable = false)
    private Instant fecha;

    /** Quién la ordenó. Vacío en los movimientos del propio banco. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id", updatable = false)
    private Usuario usuario;

    /** Lo necesita JPA para reconstruir la entidad. */
    protected Transferencia() {
    }

    public Transferencia(Usuario usuario, Cuenta origen, Cuenta destino, BigDecimal importe, String concepto) {
        this.identificador = UUID.randomUUID();
        this.usuario = usuario;
        this.origen = origen;
        this.destino = destino;
        this.importe = importe;
        this.concepto = concepto;
        // Oracle guarda microsegundos. Sin recortar, la primera respuesta y las siguientes no coincidirían.
        this.fecha = Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    public boolean puedeVerla(Usuario otro) {
        return origen.perteneceA(otro) || destino.perteneceA(otro);
    }

    public Long getId() {
        return id;
    }

    public UUID getIdentificador() {
        return identificador;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public Cuenta getOrigen() {
        return origen;
    }

    public Cuenta getDestino() {
        return destino;
    }

    public BigDecimal getImporte() {
        return importe;
    }

    public String getConcepto() {
        return concepto;
    }

    public Instant getFecha() {
        return fecha;
    }
}
