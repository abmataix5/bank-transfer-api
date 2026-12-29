package com.bancodemo.transferencias.servicio;

import java.math.BigDecimal;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bancodemo.transferencias.dominio.Apunte;
import com.bancodemo.transferencias.dominio.Cuenta;
import com.bancodemo.transferencias.dominio.EstadoCuenta;
import com.bancodemo.transferencias.dominio.TipoApunte;
import com.bancodemo.transferencias.dominio.TipoCuenta;
import com.bancodemo.transferencias.dominio.Transferencia;
import com.bancodemo.transferencias.dto.SolicitudTransferencia;
import com.bancodemo.transferencias.dto.TransferenciaRespuesta;
import com.bancodemo.transferencias.repositorio.ApunteRepository;
import com.bancodemo.transferencias.repositorio.CuentaRepository;
import com.bancodemo.transferencias.repositorio.TransferenciaRepository;

@Service
public class TransferenciaService {

    private final CuentaRepository cuentas;
    private final TransferenciaRepository transferencias;
    private final ApunteRepository apuntes;

    public TransferenciaService(
            CuentaRepository cuentas, TransferenciaRepository transferencias, ApunteRepository apuntes) {
        this.cuentas = cuentas;
        this.transferencias = transferencias;
        this.apuntes = apuntes;
    }

    /** Transferencia, apuntes y saldos se guardan en la misma transacción: o queda todo o no queda nada. */
    @Transactional
    public TransferenciaRespuesta transferir(SolicitudTransferencia solicitud) {
        if (solicitud.origen().equals(solicitud.destino())) {
            throw new TransferenciaRechazadaException(MotivoRechazo.CUENTAS_IGUALES);
        }
        Cuenta origen = buscarCuenta(solicitud.origen(), MotivoRechazo.ORIGEN_NO_ENCONTRADO);
        Cuenta destino = buscarCuenta(solicitud.destino(), MotivoRechazo.DESTINO_NO_DISPONIBLE);
        comprobar(origen, destino, solicitud.importe());

        Transferencia transferencia = transferencias.save(
                new Transferencia(origen, destino, solicitud.importe(), solicitud.concepto()));

        origen.restar(solicitud.importe());
        apuntes.save(new Apunte(transferencia, origen, TipoApunte.DEBE));

        destino.sumar(solicitud.importe());
        apuntes.save(new Apunte(transferencia, destino, TipoApunte.HABER));

        return TransferenciaRespuesta.de(transferencia);
    }

    @Transactional(readOnly = true)
    public TransferenciaRespuesta consultar(UUID identificador) {
        return transferencias.findByIdentificador(identificador)
                .map(TransferenciaRespuesta::de)
                .orElseThrow(() -> new RecursoNoEncontradoException("La transferencia no existe"));
    }

    private Cuenta buscarCuenta(String numero, MotivoRechazo motivoSiNoExiste) {
        return cuentas.findByNumeroAndTipo(numero, TipoCuenta.CLIENTE)
                .orElseThrow(() -> new TransferenciaRechazadaException(motivoSiNoExiste));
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
}
