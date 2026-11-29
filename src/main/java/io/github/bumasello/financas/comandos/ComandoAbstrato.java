package io.github.bumasello.financas.comandos;

import io.github.bumasello.financas.repo.UsuarioRepository;

/**
 * ComandoAbstrato
 */
public abstract class ComandoAbstrato implements Comando {
    protected final UsuarioRepository usuarioRepository;

    public ComandoAbstrato(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

}
