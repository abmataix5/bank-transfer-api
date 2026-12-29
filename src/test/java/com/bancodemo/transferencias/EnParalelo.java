package com.bancodemo.transferencias;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/** Ejecuta varias tareas a la vez. Ninguna empieza hasta que todos los hilos están preparados. */
final class EnParalelo {

    private static final int LIMITE_SEGUNDOS = 20;

    private EnParalelo() {
    }

    static <T> List<T> ejecutar(List<Callable<T>> tareas) throws Exception {
        CountDownLatch preparados = new CountDownLatch(tareas.size());
        CountDownLatch salida = new CountDownLatch(1);
        ExecutorService hilos = Executors.newFixedThreadPool(tareas.size());
        try {
            List<Future<T>> pendientes = new ArrayList<>();
            for (Callable<T> tarea : tareas) {
                pendientes.add(hilos.submit(() -> {
                    preparados.countDown();
                    salida.await();
                    return tarea.call();
                }));
            }
            if (!preparados.await(LIMITE_SEGUNDOS, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Los hilos no han llegado a estar preparados");
            }
            salida.countDown();

            List<T> resultados = new ArrayList<>();
            for (Future<T> pendiente : pendientes) {
                resultados.add(pendiente.get(LIMITE_SEGUNDOS, TimeUnit.SECONDS));
            }
            return resultados;
        } finally {
            hilos.shutdownNow();
        }
    }
}
