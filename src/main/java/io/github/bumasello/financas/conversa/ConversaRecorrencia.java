package io.github.bumasello.financas.conversa;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import io.github.bumasello.financas.comandos.FormatoMoeda;
import io.github.bumasello.financas.comandos.RecorrenciaComando;
import io.github.bumasello.financas.comandos.Resposta;
import io.github.bumasello.financas.domain.EstadoConversa;
import io.github.bumasello.financas.domain.Recorrencia;
import io.github.bumasello.financas.domain.Usuario;
import io.github.bumasello.financas.repo.MeioPagamentoRepository;
import io.github.bumasello.financas.repo.RecorrenciaRepository;
import io.github.bumasello.financas.repo.RecorrenciaSalva;
import io.github.bumasello.financas.repo.UsuarioRepository;

/**
 * ConversaRecorrencia
 */
public class ConversaRecorrencia extends ConversaComRascunho<RascunhoRecorrencia> {
    private final MeioPagamentoRepository meioPagamentoRepository;
    private final RecorrenciaRepository recorrenciaRepository;

    public ConversaRecorrencia(RecorrenciaRepository recorrenciaRepository,
            MeioPagamentoRepository meioPagamentoRepository, UsuarioRepository usuarioRepository) {
        super(usuarioRepository, RascunhoRecorrencia.class);
        this.meioPagamentoRepository = meioPagamentoRepository;
        this.recorrenciaRepository = recorrenciaRepository;
    }

    @Override
    public Resposta responder(long chatId, EstadoConversa estado, String texto) {

        if (chatId == 0) {
            throw new IllegalArgumentException("chatId não pode ser zero");
        }

        if (estado == null) {
            throw new IllegalArgumentException("estado nao pode ser nulo");
        }

        if (texto == null || texto.isBlank()) {
            throw new IllegalArgumentException("texto nao pode ser nulo ou vazio");
        }

        try {
            switch (estado) {
                case RECORRENCIA_MENU -> {
                    switch (texto.strip().toLowerCase()) {
                        case "listar" -> {
                            Optional<Usuario> optionalUsuário = this.usuarioRepository.buscaPorChatId(chatId);

                            if (optionalUsuário.isEmpty()) {
                                return new Resposta("Por favor digite /start para se cadastrar.");
                            }

                            Usuario usuario = optionalUsuário.get();
                            List<RecorrenciaSalva> recorrenciaSalvas = this.recorrenciaRepository
                                    .listaPorUsuario(usuario.id());

                            if (recorrenciaSalvas.isEmpty()) {
                                this.usuarioRepository.atualizaEstado(chatId, EstadoConversa.RECORRENCIA_MENU);
                                return new Resposta(
                                        "Você não possui recorrências cadastradas. Selecione 'Nova' no menu anterior para cadastrar uma recorrência.",
                                        RecorrenciaComando.BOTOES);
                            }

                            String recorrencias = recorrenciaSalvas.stream().map(r -> {
                                Recorrencia recorrencia = r.recorrencia();

                                return recorrencia.descricao() + " - " + FormatoMoeda.formatar(recorrencia.valor())
                                        + " - dia " + recorrencia.diaCobranca();
                            })
                                    .collect(Collectors.joining("\n"));

                            this.usuarioRepository.atualizaEstado(chatId, EstadoConversa.OCIOSO);
                            return new Resposta(recorrencias);

                        }
                        case "encerrar" -> {
                            this.usuarioRepository.atualizaEstado(chatId, EstadoConversa.RECORRENCIA_MENU);
                            return new Resposta("em breve");
                        }
                        case "nova" -> {
                            this.usuarioRepository.atualizaEstado(chatId, EstadoConversa.RECORRENCIA_MENU);
                            return new Resposta("em breve");
                        }
                        case "sair" -> {
                            this.usuarioRepository.atualizaEstado(chatId, EstadoConversa.OCIOSO);
                            return new Resposta("Cancelando operação.");
                        }
                        default -> {
                            return new Resposta("Pode selecionar novamente?", RecorrenciaComando.BOTOES);
                        }
                    }

                }
                default -> {
                    return new Resposta("Não entendi. Pode selecionar novamente?", RecorrenciaComando.BOTOES);
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
            return new Resposta("Não consigo continuar agora. Tente novamente mais tarde!");
        }
    }
}
