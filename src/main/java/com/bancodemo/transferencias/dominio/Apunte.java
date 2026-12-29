package com.bancodemo.transferencias.dominio;

import java.math.BigDecimal;

import org.hibernate.annotations.Immutable;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Efecto de una transferencia en una de sus dos cuentas. Una vez guardado, no cambia. */
@Entity
@Immutable
@Table(name = "apuntes")
public class Apunte {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "transferencia_id", nullable = false)
    private Transferencia transferencia;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cuenta_id", nullable = false)
    private Cuenta cuenta;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 5)
    private TipoApunte tipo;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal importe;

    @Column(name = "saldo_posterior", nullable = false, precision = 15, scale = 2)
    private BigDecimal saldoPosterior;

    /** Lo necesita JPA para reconstruir la entidad. */
    protected Apunte() {
    }

    /** Hay que crearlo después de cambiar el saldo de la cuenta, porque guarda cómo ha quedado. */
    public Apunte(Transferencia transferencia, Cuenta cuenta, TipoApunte tipo) {
        this.transferencia = transferencia;
        this.cuenta = cuenta;
        this.tipo = tipo;
        this.importe = transferencia.getImporte();
        this.saldoPosterior = cuenta.getSaldo();
    }

    public Long getId() {
        return id;
    }

    public Transferencia getTransferencia() {
        return transferencia;
    }

    public Cuenta getCuenta() {
        return cuenta;
    }

    public TipoApunte getTipo() {
        return tipo;
    }

    public BigDecimal getImporte() {
        return importe;
    }

    public BigDecimal getSaldoPosterior() {
        return saldoPosterior;
    }
}
