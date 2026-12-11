package io.github.bumasello.financas.conversa;

import java.math.BigDecimal;
import java.time.YearMonth;

/**
 * RascunhoRecorrencia
 */
public record RascunhoRecorrencia(Long usuarioId, Long meioPagamentoId, String descricao, String categoria,
        BigDecimal valor, Integer diaCobranca, YearMonth mesInicio, YearMonth mesFim, Long recorrenciaId) {
}
