package com.bancodemo.transferencias.dto;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Los importes viajan como texto para que ningún cliente los convierta en números de coma flotante. */
final class Importes {

    private Importes() {
    }

    /** Oracle devuelve 1500.00 como 1500, así que hay que recuperar los dos decimales. */
    static String aTexto(BigDecimal importe) {
        return importe.setScale(2, RoundingMode.UNNECESSARY).toPlainString();
    }
}
