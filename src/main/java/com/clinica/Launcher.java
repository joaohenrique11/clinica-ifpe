package com.clinica;

/**
 * Ponto de entrada. Existe separado de {@link App} porque, ao rodar com o
 * JavaFX no classpath (VS Code / fat-jar), a classe principal não pode
 * estender Application diretamente.
 */
public final class Launcher {
    private Launcher() {}

    public static void main(String[] args) {
        App.main(args);
    }
}
