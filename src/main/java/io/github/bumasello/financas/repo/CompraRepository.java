package io.github.bumasello.financas.repo;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import io.github.bumasello.financas.domain.Compra;
import io.github.bumasello.financas.domain.Parcela;

/**
 * CompraRepository
 */
public class CompraRepository {
    private final Database database;

    public CompraRepository(Database database) {
        this.database = database;
    }

    public Set<YearMonth> mesesGerados(long recorrenciaId) throws SQLException {
        if (recorrenciaId <= 0) {
            throw new IllegalArgumentException("recorrenciaId não pode ser zero ou negativo");
        }

        Set<YearMonth> meses = new HashSet<>();

        String sql = """
                SELECT mes_recorrencia FROM compra WHERE recorrencia_id = ?
                """;

        try (Connection conn = this.database.abrirConn(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setLong(1, recorrenciaId);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    meses.add(YearMonth.from(rs.getObject("mes_recorrencia", LocalDate.class)));
                }
            }

        }

        return meses;
    }

    public Optional<Long> salvarGerada(long usuarioId, long meioPagamentoId, Compra compra, List<Parcela> parcelas,
            long recorrenciaId, YearMonth mesRecorrencia) throws SQLException {
        if (usuarioId <= 0) {
            throw new IllegalArgumentException("usuarioId não pode ser zero ou negativo");
        }
        if (meioPagamentoId <= 0) {
            throw new IllegalArgumentException("meioPagamentoId não pode ser zero ou negativo");
        }
        if (recorrenciaId <= 0) {
            throw new IllegalArgumentException("recorrenciaId não pode ser zero ou negativo");
        }

        if (compra == null) {
            throw new IllegalArgumentException("compra nao pode ser nula");
        }

        if (mesRecorrencia == null) {
            throw new IllegalArgumentException("mesRecorrencia nao pode ser nula");
        }

        long compraId;
        String sqlCompra = """
                INSERT INTO compra
                  (usuario_id, meio_pagamento_id, data_compra, descricao, categoria, valor_total, quantidade_parcelas, recorrencia_id, mes_recorrencia)
                VALUES
                  (?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT (recorrencia_id, mes_recorrencia) DO NOTHING
                RETURNING id
                """;

        String sqlParcela = """
                INSERT INTO parcela
                  (compra_id, numero, valor, mes_fatura)
                VALUES
                  (?, ?, ?, ?)
                """;

        try (Connection conn = this.database.abrirConn();) {
            conn.setAutoCommit(false);
            try (
                    PreparedStatement pstmtCompra = conn.prepareStatement(sqlCompra);
                    PreparedStatement pstmtParcela = conn.prepareStatement(sqlParcela)) {
                pstmtCompra.setLong(1, usuarioId);
                pstmtCompra.setLong(2, meioPagamentoId);
                pstmtCompra.setObject(3, compra.dataCompra());
                pstmtCompra.setString(4, compra.descricao());
                pstmtCompra.setString(5, compra.categoria());
                pstmtCompra.setBigDecimal(6, compra.valorTotal());
                pstmtCompra.setInt(7, compra.quantidadeParcelas());
                pstmtCompra.setLong(8, recorrenciaId);
                pstmtCompra.setObject(9, mesRecorrencia.atDay(1));

                try (ResultSet rsCompra = pstmtCompra.executeQuery();) {
                    if (rsCompra.next()) {
                        compraId = rsCompra.getLong(1);
                    } else {
                        return Optional.empty();
                    }
                }
                for (Parcela p : parcelas) {
                    pstmtParcela.setLong(1, compraId);
                    pstmtParcela.setInt(2, p.numero());
                    pstmtParcela.setBigDecimal(3, p.valor());
                    pstmtParcela.setObject(4, p.mesFatura().atDay(1));

                    pstmtParcela.addBatch();
                }

                pstmtParcela.executeBatch();

                conn.commit();
                return Optional.of(compraId);
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }

        }

    }

    public BigDecimal totalMes(long usuarioId, YearMonth mes) throws SQLException {
        if (usuarioId <= 0) {
            throw new IllegalArgumentException("usuarioId não pode ser zero ou negativo");
        }
        if (mes == null) {
            throw new IllegalArgumentException("mes não pode ser nulo");
        }

        String sql = """
                SELECT COALESCE(SUM(p.valor), 0::NUMERIC(12, 2))
                FROM compra AS c
                LEFT JOIN parcela AS p
                  ON p.compra_id = c.id
                WHERE p.mes_fatura = ?
                AND c.usuario_id = ?
                """;

        try (Connection conn = this.database.abrirConn(); PreparedStatement pstmt = conn.prepareStatement(sql);) {
            pstmt.setObject(1, mes.atDay(1));
            pstmt.setLong(2, usuarioId);

            try (ResultSet rs = pstmt.executeQuery();) {
                rs.next();
                return rs.getBigDecimal(1);
            }
        }
    }

    public long salvar(long usuarioId, long meioPagamentoId, Compra compra, List<Parcela> parcelas)
            throws SQLException {
        if (usuarioId <= 0) {
            throw new IllegalArgumentException("usuarioId não pode ser zero ou negativo");
        }
        if (meioPagamentoId <= 0) {
            throw new IllegalArgumentException("meioPagamentoId não pode ser zero ou negativo");
        }
        if (compra == null) {
            throw new IllegalArgumentException("compra nao pode ser nula");
        }

        long compraId;
        String sqlCompra = """
                INSERT INTO compra
                  (usuario_id, meio_pagamento_id, data_compra, descricao, categoria, valor_total, quantidade_parcelas)
                VALUES
                  (?, ?, ?, ?, ?, ?, ?)
                RETURNING id
                """;

        String sqlParcela = """
                INSERT INTO parcela
                  (compra_id, numero, valor, mes_fatura)
                VALUES
                  (?, ?, ?, ?)
                """;

        try (Connection conn = this.database.abrirConn();) {
            conn.setAutoCommit(false);
            try (
                    PreparedStatement pstmtCompra = conn.prepareStatement(sqlCompra);
                    PreparedStatement pstmtParcela = conn.prepareStatement(sqlParcela)) {
                pstmtCompra.setLong(1, usuarioId);
                pstmtCompra.setLong(2, meioPagamentoId);
                pstmtCompra.setObject(3, compra.dataCompra());
                pstmtCompra.setString(4, compra.descricao());
                pstmtCompra.setString(5, compra.categoria());
                pstmtCompra.setBigDecimal(6, compra.valorTotal());
                pstmtCompra.setInt(7, compra.quantidadeParcelas());

                try (ResultSet rsCompra = pstmtCompra.executeQuery();) {
                    if (rsCompra.next()) {
                        compraId = rsCompra.getLong(1);
                    } else {
                        throw new SQLException("Falha ao inserir compra, nenhum ID retornado");
                    }
                }
                for (Parcela p : parcelas) {
                    pstmtParcela.setLong(1, compraId);
                    pstmtParcela.setInt(2, p.numero());
                    pstmtParcela.setBigDecimal(3, p.valor());
                    pstmtParcela.setObject(4, p.mesFatura().atDay(1));

                    pstmtParcela.addBatch();
                }

                pstmtParcela.executeBatch();

                conn.commit();
                return compraId;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }

        }

    }
}
