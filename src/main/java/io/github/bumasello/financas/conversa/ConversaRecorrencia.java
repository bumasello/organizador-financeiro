package io.github.bumasello.financas.conversa;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.text.Normalizer;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;

import com.fasterxml.jackson.core.JsonProcessingException;

import io.github.bumasello.financas.comandos.FormatoMoeda;
import io.github.bumasello.financas.comandos.RecorrenciaComando;
import io.github.bumasello.financas.comandos.Resposta;
import io.github.bumasello.financas.domain.EstadoConversa;
import io.github.bumasello.financas.domain.MeioPagamento;
import io.github.bumasello.financas.domain.Recorrencia;
import io.github.bumasello.financas.domain.TipoCategoria;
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
    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");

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
                            YearMonth mesAtual = YearMonth.now(ZoneId.of("America/Sao_Paulo"));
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

                            String recorrencias = recorrenciaSalvas.stream()
                                    .filter(r -> !r.recorrencia().encerradaAntesDe(mesAtual)).map(r -> {
                                        Recorrencia recorrencia = r.recorrencia();

                                        return recorrencia.descricao() + " - "
                                                + FormatoMoeda.formatar(recorrencia.valor())
                                                + " - dia " + recorrencia.diaCobranca();
                                    })
                                    .collect(Collectors.joining("\n"));

                            if (recorrencias.isEmpty()) {
                                this.usuarioRepository.atualizaEstado(chatId, EstadoConversa.RECORRENCIA_MENU);
                                return new Resposta(
                                        "Você não possui recorrências cadastradas. Selecione 'Nova' no menu anterior para cadastrar uma recorrência.",
                                        RecorrenciaComando.BOTOES);
                            }

                            this.usuarioRepository.atualizaEstado(chatId, EstadoConversa.OCIOSO);
                            return new Resposta(recorrencias);

                        }
                        case "encerrar" -> {
                            YearMonth mesAtual = YearMonth.now(ZoneId.of("America/Sao_Paulo"));
                            Optional<Usuario> optionalUsuario = this.usuarioRepository.buscaPorChatId(chatId);

                            if (optionalUsuario.isEmpty()) {
                                this.usuarioRepository.atualizaEstado(chatId, EstadoConversa.OCIOSO);
                                String resposta = """
                                        Digite /start para registrar um novo usuário.
                                        """;
                                return new Resposta(
                                        resposta);
                            }

                            Usuario usuario = optionalUsuario.get();

                            List<RecorrenciaSalva> recorrenciaSalvas = this.recorrenciaRepository
                                    .listaPorUsuario(usuario.id());

                            List<String> botoes = recorrenciaSalvas.stream()
                                    .filter(r -> !r.recorrencia().encerradaAntesDe(mesAtual))
                                    .map(m -> m.id() + " - " + m.recorrencia().descricao()).toList();

                            if (recorrenciaSalvas.isEmpty() || botoes.isEmpty()) {
                                this.usuarioRepository.atualizaEstado(chatId, EstadoConversa.RECORRENCIA_MENU);
                                return new Resposta(
                                        "Nenhuma recorrência encontrada. Selecione 'Nova' para cadastrar uma recorrência.",
                                        RecorrenciaComando.BOTOES);
                            }
                            this.usuarioRepository.atualizaEstado(chatId, EstadoConversa.RECORRENCIA_ENCERRAR);
                            return new Resposta("Qual das suas recorrências você deseja encerrar?", botoes);
                        }
                        case "nova" -> {
                            this.usuarioRepository.atualizaEstado(chatId, EstadoConversa.RECORRENCIA_DESCRICAO);
                            return new Resposta("Digite a decrição dessa nova recorrência.");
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
                case RECORRENCIA_DESCRICAO -> {
                    String descricao = texto.strip();

                    try {
                        Optional<Usuario> optionalUsuario = this.usuarioRepository.buscaPorChatId(chatId);

                        if (optionalUsuario.isEmpty()) {
                            this.usuarioRepository.atualizaEstado(chatId, EstadoConversa.OCIOSO);
                            return new Resposta("Digite /start para se cadastrar.");
                        }

                        Usuario usuario = optionalUsuario.get();

                        Optional<RascunhoRecorrencia> optionalRascunho = this.lerRascunho(chatId);

                        if (optionalRascunho.isPresent()) {
                            // verifica se tem algum rascunho perdido e apaga.
                            this.usuarioRepository.limpaContextoConversa(chatId);
                        }

                        RascunhoRecorrencia rascunhoRecorrencia = new RascunhoRecorrencia(usuario.id(), null, descricao,
                                null,
                                null,
                                null, null, null, null);

                        this.gravarRascunho(chatId, rascunhoRecorrencia);
                        this.usuarioRepository.atualizaEstado(chatId, EstadoConversa.RECORRENCIA_VALOR);

                        return new Resposta("Qual é o valor mensal dessa recorrência?");
                    } catch (JsonProcessingException e) {
                        return new Resposta("Não entendi o que foi digitado/selecionado.");
                    }
                }
                case RECORRENCIA_VALOR -> {
                    String valorString = texto.strip();

                    try {
                        BigDecimal valor = FormatoMoeda.ler(valorString);

                        if (valor.compareTo(BigDecimal.ZERO) <= 0) {
                            return new Resposta("Digite apenas valores positivos.");
                        }

                        try {
                            Optional<RascunhoRecorrencia> optionalRascunho = this.lerRascunho(chatId);

                            if (optionalRascunho.isEmpty()) {
                                this.usuarioRepository.atualizaEstado(chatId, EstadoConversa.RECORRENCIA_MENU);
                                return new Resposta("Selecione 'Nova' para criar uma nova recorrência",
                                        RecorrenciaComando.BOTOES);
                            }

                            RascunhoRecorrencia rascunhoRecorrencia = optionalRascunho.get();

                            RascunhoRecorrencia novoRascunho = new RascunhoRecorrencia(rascunhoRecorrencia.usuarioId(),
                                    null, rascunhoRecorrencia.descricao(), null, valor, null, null, null, null);

                            this.gravarRascunho(chatId, novoRascunho);
                            this.usuarioRepository.atualizaEstado(chatId, EstadoConversa.RECORRENCIA_CATEGORIA);

                            return new Resposta("A qual categoria essa recorrência pertence?", TipoCategoria.botoes());
                        } catch (JsonProcessingException e) {
                            return new Resposta("Não entendi o que foi digitado/selecionado.");
                        }

                    } catch (NumberFormatException e) {
                        return new Resposta(
                                "Digite apenas valores em formato de moeda. Exemplo: 'R$ 1.200,00', '1.200,00', '1200,00', '1200', etc...");
                    }
                }
                case RECORRENCIA_CATEGORIA -> {
                    String valorString = texto.strip();

                    Optional<TipoCategoria> optionalTipo = TipoCategoria.buscar(valorString);

                    if (optionalTipo.isEmpty()) {
                        return new Resposta("Por favor selecione uma das categorias abaixo.", TipoCategoria.botoes());
                    }

                    TipoCategoria categoria = optionalTipo.get();

                    try {
                        Optional<RascunhoRecorrencia> optionalRascunho = this.lerRascunho(chatId);

                        if (optionalRascunho.isEmpty()) {
                            this.usuarioRepository.atualizaEstado(chatId, EstadoConversa.RECORRENCIA_MENU);
                            return new Resposta("Selecione 'Nova' para criar uma nova recorrência",
                                    RecorrenciaComando.BOTOES);
                        }

                        RascunhoRecorrencia rascunhoRecorrencia = optionalRascunho.get();

                        RascunhoRecorrencia novoRascunho = new RascunhoRecorrencia(rascunhoRecorrencia.usuarioId(),
                                null, rascunhoRecorrencia.descricao(), categoria.getNome(), rascunhoRecorrencia.valor(),
                                null, null,
                                null, null);

                        this.gravarRascunho(chatId, novoRascunho);

                        List<MeioPagamento> meios = meioPagamentoRepository.buscaPorUsuario(novoRascunho.usuarioId());

                        List<String> nomes = meios.stream().map(MeioPagamento::nome).toList();

                        this.usuarioRepository.atualizaEstado(chatId, EstadoConversa.RECORRENCIA_CARTAO);
                        return new Resposta("Selecione o cartão que foi utilizado na recorrência.", nomes);
                    } catch (JsonProcessingException e) {
                        return new Resposta("Não entendi o que foi digitado/selecionado.");
                    }
                }
                case RECORRENCIA_CARTAO -> {
                    String valorString = texto.strip();
                    try {

                        Optional<RascunhoRecorrencia> optionalRascunho = this.lerRascunho(chatId);

                        if (optionalRascunho.isEmpty()) {
                            this.usuarioRepository.atualizaEstado(chatId, EstadoConversa.RECORRENCIA_MENU);
                            return new Resposta("Selecione 'Nova' para criar uma nova recorrência",
                                    RecorrenciaComando.BOTOES);
                        }

                        RascunhoRecorrencia rascunhoRecorrencia = optionalRascunho.get();
                        Optional<Long> optionalMeioId = this.meioPagamentoRepository
                                .buscaIdPorNome(rascunhoRecorrencia.usuarioId(), valorString);

                        if (optionalMeioId.isEmpty()) {
                            List<MeioPagamento> meios = meioPagamentoRepository
                                    .buscaPorUsuario(rascunhoRecorrencia.usuarioId());

                            List<String> nomes = meios.stream().map(MeioPagamento::nome).toList();

                            return new Resposta(
                                    "Meio de pagamento não encontrado. Selecione um desses cartões abaixo.", nomes);
                        }

                        Long meioId = optionalMeioId.get();

                        RascunhoRecorrencia novoRascunho = new RascunhoRecorrencia(rascunhoRecorrencia.usuarioId(),
                                meioId, rascunhoRecorrencia.descricao(), rascunhoRecorrencia.categoria(),
                                rascunhoRecorrencia.valor(),
                                null, null,
                                null, null);

                        this.gravarRascunho(chatId, novoRascunho);
                        this.usuarioRepository.atualizaEstado(chatId, EstadoConversa.RECORRENCIA_COBRANCA);

                        return new Resposta(
                                "Em qual dia do mês será cobrada essa recorrência? Digite números inteiros e positivos entre 1 e 31.");

                    } catch (JsonProcessingException e) {
                        return new Resposta("Não entendi o que foi digitado/selecionado.");
                    }

                }
                case RECORRENCIA_COBRANCA -> {
                    String valorString = texto.strip();

                    try {
                        int diaCobranca = Integer.parseInt(valorString);

                        if (diaCobranca <= 0 || diaCobranca >= 32) {
                            return new Resposta(
                                    "Digite números inteiros e positivos entre 1 e 31.");
                        }

                        try {

                            Optional<RascunhoRecorrencia> optionalRascunho = this.lerRascunho(chatId);

                            if (optionalRascunho.isEmpty()) {
                                this.usuarioRepository.atualizaEstado(chatId, EstadoConversa.RECORRENCIA_MENU);
                                return new Resposta("Selecione 'Nova' para criar uma nova recorrência",
                                        RecorrenciaComando.BOTOES);
                            }

                            RascunhoRecorrencia rascunhoRecorrencia = optionalRascunho.get();

                            RascunhoRecorrencia novoRascunho = new RascunhoRecorrencia(rascunhoRecorrencia.usuarioId(),
                                    rascunhoRecorrencia.meioPagamentoId(), rascunhoRecorrencia.descricao(),
                                    rascunhoRecorrencia.categoria(),
                                    rascunhoRecorrencia.valor(),
                                    diaCobranca, null, null,
                                    null);

                            this.gravarRascunho(chatId, novoRascunho);
                            this.usuarioRepository.atualizaEstado(chatId, EstadoConversa.RECORRENCIA_INICIO);

                            return new Resposta(
                                    "Em qual mês será iniciada essa recorrência?", List.of("Este mês", "Próximo mês"));

                        } catch (JsonProcessingException e) {
                            return new Resposta("Não entendi o que foi digitado/selecionado.");
                        }
                    } catch (NumberFormatException e) {
                        return new Resposta(
                                "Digite números inteiros e positivos entre 1 e 31.");
                    }
                }
                case RECORRENCIA_INICIO -> {
                    String valorString = texto.strip();
                    String normalizada = this.normalizar(valorString);

                    if (!normalizada.equals(this.normalizar("Este mês"))
                            && !normalizada.equals(this.normalizar("Próximo mês"))) {
                        return new Resposta("Por favor, escolha um dos botões abaixo.",
                                List.of("Este mês", "Próximo mês"));
                    }

                    try {
                        Optional<RascunhoRecorrencia> optionalRascunho = this.lerRascunho(chatId);

                        if (optionalRascunho.isEmpty()) {
                            this.usuarioRepository.atualizaEstado(chatId, EstadoConversa.RECORRENCIA_MENU);
                            return new Resposta("Selecione 'Nova' para criar uma nova recorrência",
                                    RecorrenciaComando.BOTOES);
                        }

                        RascunhoRecorrencia rascunhoRecorrencia = optionalRascunho.get();

                        RascunhoRecorrencia novoRascunho = new RascunhoRecorrencia(rascunhoRecorrencia.usuarioId(),
                                rascunhoRecorrencia.meioPagamentoId(), rascunhoRecorrencia.descricao(),
                                rascunhoRecorrencia.categoria(),
                                rascunhoRecorrencia.valor(),
                                rascunhoRecorrencia.diaCobranca(),
                                normalizada.equals(
                                        this.normalizar("Este mês")) ? YearMonth.now(ZoneId.of("America/Sao_Paulo"))
                                                : YearMonth.now(ZoneId.of("America/Sao_Paulo")).plusMonths(1),
                                null, null);

                        Recorrencia recorrencia = new Recorrencia(novoRascunho.descricao(), novoRascunho.valor(),
                                novoRascunho.categoria(), novoRascunho.diaCobranca(), novoRascunho.mesInicio(), null);

                        this.recorrenciaRepository.salvar(novoRascunho.usuarioId(), novoRascunho.meioPagamentoId(),
                                recorrencia);

                        this.usuarioRepository.atualizaEstado(chatId, EstadoConversa.OCIOSO);
                        this.usuarioRepository.limpaContextoConversa(chatId);

                        return new Resposta("Recorrência criada com sucesso. Recorrência: " + novoRascunho.descricao()
                                + " de " + FormatoMoeda.formatar(novoRascunho.valor()) + " cadastrada, todo dia: "
                                + novoRascunho.diaCobranca() + " a partir de " + novoRascunho.mesInicio());
                    } catch (JsonProcessingException e) {
                        return new Resposta("Não entendi o que foi digitado/selecionado.");
                    }
                }
                case RECORRENCIA_ENCERRAR -> {
                    YearMonth mesAtual = YearMonth.now(ZoneId.of("America/Sao_Paulo"));
                    String recorrencia = texto.strip();
                    long recorrenciaId;

                    Optional<Usuario> optionalUsuario = this.usuarioRepository.buscaPorChatId(chatId);

                    if (optionalUsuario.isEmpty()) {
                        this.usuarioRepository.atualizaEstado(chatId, EstadoConversa.OCIOSO);
                        String resposta = """
                                Digite /start para registrar um novo usuário.
                                """;
                        return new Resposta(
                                resposta);
                    }

                    Usuario usuario = optionalUsuario.get();

                    List<RecorrenciaSalva> recorrenciaSalvas = this.recorrenciaRepository
                            .listaPorUsuario(usuario.id());

                    List<String> botoes = recorrenciaSalvas.stream()
                            .filter(r -> !r.recorrencia().encerradaAntesDe(mesAtual))
                            .map(m -> m.id() + " - " + m.recorrencia().descricao()).toList();

                    try {
                        recorrenciaId = Long.parseLong(recorrencia.split("-")[0].strip());
                    } catch (NumberFormatException e) {
                        return new Resposta("Não consegui entender o que você digitou. Selecione novamente.", botoes);
                    }

                    Optional<RecorrenciaSalva> optionalRecorrenciaSalva = recorrenciaSalvas.stream()
                            .filter(m -> m.id() == recorrenciaId).findFirst();

                    if (optionalRecorrenciaSalva.isEmpty()) {
                        String resposta = """
                                Não encontrei a recorrência que você enviou. Pode selecionar alguma da lista abaixo?
                                        """;
                        return new Resposta(
                                resposta, botoes);
                    }

                    RecorrenciaSalva recorrenciaSalva = optionalRecorrenciaSalva.get();

                    RascunhoRecorrencia rascunho = new RascunhoRecorrencia(usuario.id(), null, null, null, null, null,
                            recorrenciaSalva.recorrencia().mesInicio(), null, recorrenciaSalva.id());

                    try {
                        this.gravarRascunho(chatId, rascunho);
                    } catch (JsonProcessingException e) {
                        return new Resposta("Não entendi o que foi digitado/selecionado.");
                    }

                    this.usuarioRepository.atualizaEstado(chatId, EstadoConversa.RECORRENCIA_ATE_QUANDO);
                    return new Resposta("Até quando ainda cobra?",
                            List.of("1 - Cobra este mês ainda", "2 - Já não cobra este mês"));
                }
                case RECORRENCIA_ATE_QUANDO -> {
                    String valorString = texto.strip();
                    String selecao;

                    try {
                        selecao = valorString.split("-")[0].strip();
                    } catch (IndexOutOfBoundsException e) {
                        return new Resposta("Selecione um dos dois abaixo.",
                                List.of("1 - Cobra este mês ainda", "2 - Já não cobra este mês"));
                    }

                    if (!selecao.equals("1") && !selecao.equals("2")) {
                        return new Resposta("Selecione um dos dois abaixo.",
                                List.of("1 - Cobra este mês ainda", "2 - Já não cobra este mês"));
                    }

                    YearMonth mesFim = selecao.equals("1") ? YearMonth.now(ZoneId.of("America/Sao_Paulo"))
                            : YearMonth.now(ZoneId.of("America/Sao_Paulo")).minusMonths(1);

                    try {

                        Optional<RascunhoRecorrencia> optionalRascunho = this.lerRascunho(chatId);

                        if (optionalRascunho.isEmpty()) {
                            this.usuarioRepository.atualizaEstado(chatId, EstadoConversa.RECORRENCIA_MENU);
                            return new Resposta("Selecione 'Nova' para criar uma nova recorrência",
                                    RecorrenciaComando.BOTOES);
                        }

                        RascunhoRecorrencia rascunhoRecorrencia = optionalRascunho.get();

                        if (mesFim.isBefore(rascunhoRecorrencia.mesInicio())) {
                            this.usuarioRepository.limpaContextoConversa(chatId);
                            this.usuarioRepository.atualizaEstado(chatId, EstadoConversa.OCIOSO);
                            return new Resposta("Essa recorrência ainda não começou.");
                        }

                        this.recorrenciaRepository.encerrar(rascunhoRecorrencia.recorrenciaId(),
                                rascunhoRecorrencia.usuarioId(), mesFim);

                        this.usuarioRepository.limpaContextoConversa(chatId);
                        this.usuarioRepository.atualizaEstado(chatId, EstadoConversa.OCIOSO);
                        return new Resposta("Recorrência encerrada. Última cobrança em: "
                                + mesFim.format(DateTimeFormatter.ofPattern("MM/yyyy")));

                    } catch (JsonProcessingException e) {
                        return new Resposta("Não entendi o que foi digitado/selecionado.");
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

    private String normalizar(String input) {
        if (input == null) {
            return "";
        }

        String semAcento = Normalizer.normalize(input, Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "");

        return semAcento.strip().toLowerCase(PT_BR);

    }
}
