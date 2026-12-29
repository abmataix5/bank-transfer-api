package com.bancodemo.transferencias.dominio;

import java.math.BigDecimal;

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

@Entity
@Table(name = "cuentas")
public class Cuenta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false, length = 24)
    private String numero;

    @Column(nullable = false, length = 100)
    private String titular;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 10)
    private TipoCuenta tipo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private EstadoCuenta estado;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal saldo;

    /** Vacío en la cuenta interna del banco. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id", updatable = false)
    private Usuario usuario;

    /** Lo necesita JPA para reconstruir la entidad. */
    protected Cuenta() {
    }

    public void sumar(BigDecimal importe) {
        saldo = saldo.add(importe);
    }

    public void restar(BigDecimal importe) {
        saldo = saldo.subtract(importe);
    }

    public boolean perteneceA(Usuario otro) {
        return usuario != null && usuario.getId().equals(otro.getId());
    }

    public Long getId() {
        return id;
    }

    public String getNumero() {
        return numero;
    }

    public String getTitular() {
        return titular;
    }

    public TipoCuenta getTipo() {
        return tipo;
    }

    public EstadoCuenta getEstado() {
        return estado;
    }

    public BigDecimal getSaldo() {
        return saldo;
    }
}
