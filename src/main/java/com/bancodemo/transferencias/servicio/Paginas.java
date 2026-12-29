package com.bancodemo.transferencias.servicio;

import org.springframework.data.domain.PageRequest;

final class Paginas {

    private Paginas() {
    }

    /** JPA cuenta las filas que se salta con un int. Más allá de ese límite no hay datos: sale una página vacía. */
    static PageRequest de(int pagina, int tamano) {
        return PageRequest.of(Math.min(pagina, Integer.MAX_VALUE / tamano), tamano);
    }
}
