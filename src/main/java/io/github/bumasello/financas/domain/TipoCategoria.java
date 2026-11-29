package io.github.bumasello.financas.domain;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * TipoCatgoria
 */
public enum TipoCategoria {
    ALIMENTACAO("Alimentação"), TRANSPORTE("Transporte"), LAZER("Lazer"), MORADIA("Moradia"), SAUDE("Saúde"),
    COMPRAS("Compras"), OUTROS("Outros");

    private final String nome;

    private TipoCategoria(String nome) {
        this.nome = nome;
    }

    public String getNome() {
        return nome;
    }

    public static Optional<TipoCategoria> buscar(String texto) {

        return Arrays.stream(TipoCategoria.values()).filter(m -> m.getNome().equalsIgnoreCase(texto)).findFirst();
    }

    public static List<String> botoes() {

        return Arrays.stream(TipoCategoria.values()).map(TipoCategoria::getNome).toList();

    }
}
