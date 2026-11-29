package io.github.bumasello.financas.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

public class TipoCategoriaTest {

    @Test
    public void achaOCerto() {

        assertEquals(Optional.of(TipoCategoria.MORADIA), TipoCategoria.buscar("Moradia"));
    }

    @Test
    public void achaOCertoDeNovo() {

        assertEquals(Optional.of(TipoCategoria.MORADIA), TipoCategoria.buscar("moradia"));
    }

    @Test
    public void achaAlimentacao() {

        assertEquals(Optional.of(TipoCategoria.ALIMENTACAO), TipoCategoria.buscar("Alimentação"));
    }

    @Test
    public void deveSerTrue() {
        Optional<TipoCategoria> optional = TipoCategoria.buscar("Não Existe");

        assertTrue(optional.isEmpty());
    }

    @Test
    public void deveSerVazio() {
        assertEquals(Optional.empty(), TipoCategoria.buscar(null));
    }

    @Test
    public void deveRetornarUmaLista() {
        List<String> lista = List.of("Alimentação", "Transporte", "Lazer", "Moradia", "Saúde", "Compras",
                "Outros");

        assertEquals(lista, TipoCategoria.botoes());
    }
}
