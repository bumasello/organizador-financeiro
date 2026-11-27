package io.github.bumasello.financas.service;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import io.github.bumasello.financas.domain.CalculadoraFatura;
import io.github.bumasello.financas.domain.Compra;
import io.github.bumasello.financas.domain.MeioPagamento;
import io.github.bumasello.financas.domain.Parcela;
import io.github.bumasello.financas.domain.Recorrencia;
import io.github.bumasello.financas.repo.CompraRepository;
import io.github.bumasello.financas.repo.MeioPagamentoRepository;
import io.github.bumasello.financas.repo.RecorrenciaRepository;
import io.github.bumasello.financas.repo.RecorrenciaSalva;

/**
 * GeradorRecorrencias
 */
public class GeradorRecorrencias {

    private final MeioPagamentoRepository meioPagamentoRepository;
    private final CompraRepository compraRepository;
    private final RecorrenciaRepository recorrenciaRepository;

    public GeradorRecorrencias(MeioPagamentoRepository meioPagamentoRepository, CompraRepository compraRepository,
            RecorrenciaRepository recorrenciaRepository) {
        this.meioPagamentoRepository = meioPagamentoRepository;
        this.compraRepository = compraRepository;
        this.recorrenciaRepository = recorrenciaRepository;
    }

    public int gerarAte(long usuarioId, YearMonth limite) throws SQLException {
        if (usuarioId <= 0) {
            throw new IllegalArgumentException("usuarioId nao pode ser menor ou igual a zero");
        }

        if (limite == null) {
            throw new IllegalArgumentException("limite nao pode ser null");
        }

        List<RecorrenciaSalva> recorrenciaSalvas = this.recorrenciaRepository.listaPorUsuario(usuarioId);
        int quantidadeComprasGravadas = 0;

        for (RecorrenciaSalva r : recorrenciaSalvas) {
            Recorrencia recorrencia = r.recorrencia();
            MeioPagamento meio = this.meioPagamentoRepository.buscaPorId(r.meioPagamentoId())
                    .orElseThrow(() -> new IllegalStateException("recorrencia nao pode ter meio de pagamento nulo"));

            Set<YearMonth> mesesGerados = this.compraRepository.mesesGerados(r.id());
            List<YearMonth> mesesAte = recorrencia.mesesAte(limite);

            for (YearMonth mes : mesesAte) {
                if (mesesGerados.contains(mes)) {
                    continue;
                }

                LocalDate dataCobranca = recorrencia.dataCobranca(mes);

                Compra compra = new Compra(dataCobranca, recorrencia.descricao(), recorrencia.categoria(),
                        recorrencia.valor(), 1);

                List<Parcela> parcelas = CalculadoraFatura.parcelar(meio, dataCobranca, recorrencia.valor(), 1);

                Optional<Long> idGerada = this.compraRepository.salvarGerada(usuarioId, r.meioPagamentoId(), compra,
                        parcelas, r.id(), mes);

                if (idGerada.isPresent()) {
                    quantidadeComprasGravadas += 1;
                }
            }

        }

        return quantidadeComprasGravadas;
    }
}
