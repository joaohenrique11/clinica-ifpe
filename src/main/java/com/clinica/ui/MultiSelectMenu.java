package com.clinica.ui;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import javafx.scene.control.CheckBox;
import javafx.scene.control.CustomMenuItem;
import javafx.scene.control.MenuButton;

/** Lista suspensa com seleção múltipla (marcar uma ou mais opções). */
public class MultiSelectMenu extends MenuButton {
    private final String rotulo;
    private final List<CheckBox> caixas = new ArrayList<>();

    public MultiSelectMenu(String rotulo) {
        super(rotulo);
        this.rotulo = rotulo;
        setMaxWidth(Double.MAX_VALUE);
    }

    public void setOpcoes(Collection<String> opcoes) {
        getItems().clear();
        caixas.clear();
        for (String o : opcoes) {
            CheckBox cb = new CheckBox(o);
            cb.setOnAction(e -> atualizarTexto());
            CustomMenuItem item = new CustomMenuItem(cb, false); // não fecha o menu ao marcar
            getItems().add(item);
            caixas.add(cb);
        }
        atualizarTexto();
    }

    public List<String> selecionados() {
        List<String> r = new ArrayList<>();
        for (CheckBox cb : caixas) if (cb.isSelected()) r.add(cb.getText());
        return r;
    }

    public void limpar() {
        caixas.forEach(cb -> cb.setSelected(false));
        atualizarTexto();
    }

    private void atualizarTexto() {
        List<String> sel = selecionados();
        setText(sel.isEmpty() ? rotulo : rotulo + " (" + sel.size() + ")");
    }
}
