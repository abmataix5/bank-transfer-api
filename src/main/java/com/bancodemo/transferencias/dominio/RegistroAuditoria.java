package com.bancodemo.transferencias.dominio;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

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
@Table(name = "auditoria")
public class RegistroAuditoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false)
    private Instant fecha;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id", updatable = false)
    private Usuario usuario;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 20)
    private AccionAuditada accion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 10)
    private ResultadoAuditado resultado;

    @Column(updatable = false, length = 40)
    private String motivo;

    @Column(updatable = false)
    private UUID transferencia;

    @Column(updatable = false, length = 36)
    private String peticion;

    /** Lo necesita JPA para reconstruir la entidad. */
    protected RegistroAuditoria() {
    }

    private RegistroAuditoria(Usuario usuario, AccionAuditada accion, ResultadoAuditado resultado, String motivo,
            UUID transferencia, String peticion) {
        this.fecha = Instant.now().truncatedTo(ChronoUnit.MICROS);
        this.usuario = usuario;
        this.accion = accion;
        this.resultado = resultado;
        this.motivo = motivo;
        this.transferencia = transferencia;
        this.peticion = peticion;
    }

    public static RegistroAuditoria transferenciaHecha(Usuario usuario, UUID transferencia, String peticion) {
        return new RegistroAuditoria(
                usuario, AccionAuditada.TRANSFERENCIA, ResultadoAuditado.HECHO, null, transferencia, peticion);
    }

    /** El usuario puede ser null: alguien ha intentado entrar con uno que no existe. */
    public static RegistroAuditoria rechazo(Usuario usuario, AccionAuditada accion, String motivo, String peticion) {
        return new RegistroAuditoria(usuario, accion, ResultadoAuditado.RECHAZADO, motivo, null, peticion);
    }

    public Long getId() {
        return id;
    }

    public Instant getFecha() {
        return fecha;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public AccionAuditada getAccion() {
        return accion;
    }

    public ResultadoAuditado getResultado() {
        return resultado;
    }

    public String getMotivo() {
        return motivo;
    }

    public UUID getTransferencia() {
        return transferencia;
    }

    public String getPeticion() {
        return peticion;
    }
}
