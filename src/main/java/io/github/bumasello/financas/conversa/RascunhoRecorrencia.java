package io.github.bumasello.financas.conversa;

import java.math.BigDecimal;
import java.time.YearMonth;

/**
 * RascunhoRecorrencia
 */
public record RascunhoRecorrencia(long usuarioId, long meioPagamentoId, String descricao, String categoria,
        BigDecimal valor, int diaCobranca, YearMonth mesInicio, YearMonth mesFim) {
}
