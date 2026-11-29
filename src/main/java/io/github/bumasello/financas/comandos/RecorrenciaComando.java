package io.github.bumasello.financas.comandos;

import java.sql.SQLException;
import java.util.List;

import io.github.bumasello.financas.domain.EstadoConversa;
import io.github.bumasello.financas.repo.UsuarioRepository;

/**
 * RecorrenciaComando
 */
public class RecorrenciaComando extends ComandoAbstrato {
    public static final List<String> BOTOES = List.of("Listar", "Nova", "Encerrar", "Sair");

    public RecorrenciaComando(UsuarioRepository usuarioRepository) {
        super(usuarioRepository);
    }

    @Override
    public Resposta executar(long chatId, String texto) {
        try {
            this.usuarioRepository.atualizaEstado(chatId, EstadoConversa.RECORRENCIA_MENU);

            return new Resposta("Selecione um dos botões abaixo:", BOTOES);
        } catch (SQLException e) {
            e.printStackTrace();
            return new Resposta("Não consigo iniciar agora. Tente novamente mais tarde!");
        }

    }
}
