package com.clinica.util;

import com.clinica.model.UsuarioLogado;

/** Usuário atualmente autenticado. */
public final class Sessao {
    private static UsuarioLogado usuario;

    private Sessao() {}

    public static UsuarioLogado usuario() { return usuario; }

    public static void entrar(UsuarioLogado u) { usuario = u; }

    public static void sair() { usuario = null; }
}
