package com.bancodemo.transferencias.servicio;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.bancodemo.transferencias.dominio.Apunte;
import com.bancodemo.transferencias.dominio.ClaveIdempotencia;
import com.bancodemo.transferencias.dominio.Cuenta;
import com.bancodemo.transferencias.dominio.EstadoCuenta;
import com.bancodemo.transferencias.dominio.TipoApunte;
import com.bancodemo.transferencias.dominio.TipoCuenta;
import com.bancodemo.transferencias.dominio.Transferencia;
import com.bancodemo.transferencias.dominio.Usuario;
import com.bancodemo.transferencias.dto.SolicitudTransferencia;
import com.bancodemo.transferencias.dto.TransferenciaRespuesta;
import com.bancodemo.transferencias.repositorio.ApunteRepository;
import com.bancodemo.transferencias.repositorio.ClaveIdempotenciaRepository;
import com.bancodemo.transferencias.repositorio.CuentaRepository;
import com.bancodemo.transferencias.repositorio.TransferenciaRepository;

/** Mueve el dinero. Clave, transferencia, apuntes, saldos y auditoría van en la misma transacción: o queda todo o nada. */
@Component
class EjecutorDeTransferencias {

    private final CuentaRepository cuentas;
    private final TransferenciaRepository transferencias;
    private final ApunteRepository apuntes;
    private final ClaveIdempotenciaRepository claves;
    private final AuditoriaService auditoria;

    EjecutorDeTransferencias(CuentaRepository cuentas, TransferenciaRepository transferencias,
            ApunteRepository apuntes, ClaveIdempotenciaRepository claves, AuditoriaService auditoria) {
        this.cuentas = cuentas;
        this.transferencias = transferencias;
        this.apuntes = apuntes;
        this.claves = claves;
        this.auditoria = auditoria;
    }

    @Transactional
    public TransferenciaRespuesta ejecutar(
            Usuario usuario, UUID clave, byte[] huella, SolicitudTransferencia solicitud) {
        // Primero las cuentas: su bloqueo tiene un límite de espera y el de una clave repetida no.
        CuentasBloqueadas bloqueadas = bloquear(usuario, solicitud.origen(), solicitud.destino());
        // Antes de mirar el saldo: si la petición es repetida, la original puede haberlo gastado ya.
        ClaveIdempotencia claveGuardada = reservar(usuario, clave, huella);
        Cuenta origen = bloqueadas.origen();
        Cuenta destino = bloqueadas.destino();
        comprobar(origen, destino, solicitud.importe());

        Transferencia transferencia = transferencias.save(
                new Transferencia(usuario, origen, destino, solicitud.importe(), solicitud.concepto()));
        claveGuardada.asignar(transferencia);

        origen.restar(solicitud.importe());
        apuntes.save(new Apunte(transferencia, origen, TipoApunte.DEBE));

        destino.sumar(solicitud.importe());
        apuntes.save(new Apunte(transferencia, destino, TipoApunte.HABER));

        auditoria.transferenciaHecha(usuario, transferencia.getIdentificador());
        return TransferenciaRespuesta.de(transferencia);
    }

    /** La restricción única de Oracle decide qué petición llega primero, aunque haya varias copias de la API. */
    private ClaveIdempotencia reservar(Usuario usuario, UUID clave, byte[] huella) {
        try {
            return claves.saveAndFlush(new ClaveIdempotencia(usuario, clave, huella));
        } catch (DataIntegrityViolationException ex) {
            throw new ClaveRepetidaException(ex);
        }
    }

    /**
     * Bloquea siempre primero la cuenta con el número menor. Si cada transferencia empezara por su origen,
     * una de A a B y otra de B a A podrían quedarse esperando la una a la otra.
     */
    private CuentasBloqueadas bloquear(Usuario usuario, String numeroOrigen, String numeroDestino) {
        Optional<Cuenta> origen;
        Optional<Cuenta> destino;
        if (numeroOrigen.compareTo(numeroDestino) < 0) {
            origen = bloquear(numeroOrigen);
            destino = bloquear(numeroDestino);
        } else {
            destino = bloquear(numeroDestino);
            origen = bloquear(numeroOrigen);
        }
        return new CuentasBloqueadas(
                // Una cuenta de otra persona responde igual que una que no existe.
                origen.filter(cuenta -> cuenta.perteneceA(usuario)).orElseThrow(() -> new TransferenciaRechazadaException(MotivoRechazo.ORIGEN_NO_ENCONTRADO)),
                destino.orElseThrow(() -> new TransferenciaRechazadaException(MotivoRechazo.DESTINO_NO_DISPONIBLE)));
    }

    private Optional<Cuenta> bloquear(String numero) {
        return cuentas.findConBloqueoByNumeroAndTipo(numero, TipoCuenta.CLIENTE);
    }

    private void comprobar(Cuenta origen, Cuenta destino, BigDecimal importe) {
        if (origen.getEstado() == EstadoCuenta.BLOQUEADA) {
            throw new TransferenciaRechazadaException(MotivoRechazo.ORIGEN_BLOQUEADO);
        }
        if (destino.getEstado() == EstadoCuenta.BLOQUEADA) {
            throw new TransferenciaRechazadaException(MotivoRechazo.DESTINO_NO_DISPONIBLE);
        }
        if (origen.getSaldo().compareTo(importe) < 0) {
            throw new TransferenciaRechazadaException(MotivoRechazo.SALDO_INSUFICIENTE);
        }
    }

    private record CuentasBloqueadas(Cuenta origen, Cuenta destino) {
    }
}
