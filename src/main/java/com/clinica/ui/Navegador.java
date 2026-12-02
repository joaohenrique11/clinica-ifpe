package com.clinica.ui;

import javafx.scene.Node;
import javafx.stage.Window;

/** Navegação entre telas do sistema. */
public interface Navegador {
    void ir(Node view, String titulo);

    void irHome();

    Window janela();
}
