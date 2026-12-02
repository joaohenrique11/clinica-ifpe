package com.clinica.ui;

import com.clinica.util.Fmt;
import java.sql.SQLException;
import java.sql.SQLNonTransientConnectionException;
import java.sql.SQLTransientConnectionException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Map;
import java.util.function.Function;
import javafx.beans.binding.Bindings;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.StringConverter;

/** Componentes e diálogos reutilizáveis da interface. */
public final class Ui {
    private Ui() {}

    // ------------------------------------------------------------- Mensagens
    public static void info(String msg) { alerta(Alert.AlertType.INFORMATION, "Informação", msg); }

    public static void aviso(String msg) { alerta(Alert.AlertType.WARNING, "Atenção", msg); }

    public static void erro(String msg) { alerta(Alert.AlertType.ERROR, "Erro", msg); }

    public static void erro(Throwable t) {
        t.printStackTrace();
        erro(mensagem(t));
    }

    public static boolean confirmar(String msg) {
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, msg, ButtonType.YES, ButtonType.NO);
        a.setTitle("Confirmação");
        a.setHeaderText(null);
        a.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        return a.showAndWait().filter(b -> b == ButtonType.YES).isPresent();
    }

    private static void alerta(Alert.AlertType tipo, String titulo, String msg) {
        Alert a = new Alert(tipo, msg, ButtonType.OK);
        a.setTitle(titulo);
        a.setHeaderText(null);
        a.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        a.showAndWait();
    }

    /** Converte exceções técnicas em mensagens amigáveis. */
    public static String mensagem(Throwable t) {
        if (t instanceof SQLException s) {
            if (s.getErrorCode() == 1062 || s.getSQLState() != null && s.getSQLState().startsWith("23") && s.getMessage() != null
                    && s.getMessage().toLowerCase().contains("duplicate")) {
                return "Já existe um registro com esses dados (CPF ou CRM já cadastrado).";
            }
            if (t instanceof SQLTransientConnectionException || t instanceof SQLNonTransientConnectionException
                    || s.getSQLState() != null && s.getSQLState().startsWith("08")) {
                return "Não foi possível conectar ao banco de dados: " + s.getMessage();
            }
        }
        String m = t.getMessage();
        return m == null || m.isBlank() ? t.getClass().getSimpleName() : m;
    }

    // ----------------------------------------------------------- Componentes
    public static Button botao(String texto, String estilo, Runnable acao) {
        Button b = new Button(texto);
        b.getStyleClass().add(estilo);
        b.setOnAction(e -> acao.run());
        return b;
    }

    public static Label titulo(String texto) {
        Label l = new Label(texto);
        l.getStyleClass().add("titulo");
        l.setWrapText(true);
        return l;
    }

    public static Label subtitulo(String texto) {
        Label l = new Label(texto);
        l.getStyleClass().add("subtitulo");
        l.setWrapText(true);
        return l;
    }

    /** Campo de formulário (rótulo + controle) com largura-base que quebra de linha conforme a janela. */
    public static VBox campo(String rotulo, Node controle) {
        Label l = new Label(rotulo);
        l.getStyleClass().add("campo-label");
        if (controle instanceof Region r) r.setMaxWidth(Double.MAX_VALUE);
        VBox v = new VBox(4, l, controle);
        v.setPrefWidth(280);
        v.setMinWidth(180);
        return v;
    }

    /** Campo que ocupa a linha inteira do FlowPane pai. */
    public static VBox campoLargo(FlowPane pai, String rotulo, Node controle) {
        VBox v = campo(rotulo, controle);
        v.prefWidthProperty().bind(Bindings.max(180, pai.widthProperty().subtract(4)));
        return v;
    }

    public static FlowPane fluxo() {
        FlowPane f = new FlowPane(16, 12);
        return f;
    }

    /** Envolve o conteúdo numa área de rolagem que acompanha a largura da janela. */
    public static ScrollPane rolavel(Node conteudo) {
        ScrollPane sp = new ScrollPane(conteudo);
        sp.setFitToWidth(true);
        sp.getStyleClass().add("rolagem");
        return sp;
    }

    public static VBox card(Node... filhos) {
        VBox c = new VBox(12, filhos);
        c.getStyleClass().add("card");
        return c;
    }

    public static DatePicker datePicker() {
        DatePicker d = new DatePicker();
        d.setPromptText("dd/mm/aaaa");
        d.setMaxWidth(Double.MAX_VALUE);
        d.setConverter(new StringConverter<>() {
            @Override
            public String toString(LocalDate x) { return Fmt.data(x); }

            @Override
            public LocalDate fromString(String s) {
                try {
                    return s == null || s.isBlank() ? null : LocalDate.parse(s.trim(), Fmt.DATA);
                } catch (DateTimeParseException e) {
                    return null;
                }
            }
        });
        return d;
    }

    public static <T> TableColumn<T, String> coluna(String titulo, Function<T, String> valor, double largura) {
        TableColumn<T, String> c = new TableColumn<>(titulo);
        c.setCellValueFactory(d -> new SimpleStringProperty(Fmt.nvl(valor.apply(d.getValue()))));
        c.setPrefWidth(largura);
        return c;
    }

    @SuppressWarnings("deprecation")
    public static <T> TableView<T> tabela(String vazio) {
        TableView<T> t = new TableView<>();
        t.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        t.setPlaceholder(new Label(vazio));
        VBox.setVgrow(t, Priority.ALWAYS);
        return t;
    }

    // ------------------------------------------------------ Janela separada
    /** Abre uma janela separada (não modal) com pares "rótulo: valor". */
    public static void janelaDetalhes(Window dono, String titulo, Map<String, String> dados) {
        GridPane grade = new GridPane();
        grade.setHgap(14);
        grade.setVgap(8);
        int linha = 0;
        for (Map.Entry<String, String> e : dados.entrySet()) {
            Label k = new Label(e.getKey());
            k.getStyleClass().add("campo-label");
            k.setMinWidth(130);
            k.setMaxWidth(160);
            k.setWrapText(true);
            Label v = new Label(e.getValue() == null || e.getValue().isBlank() ? "—" : e.getValue());
            v.setWrapText(true);
            v.setMaxWidth(Double.MAX_VALUE);
            GridPane.setHgrow(v, Priority.ALWAYS);
            GridPane.setValignment(k, javafx.geometry.VPos.TOP);
            grade.add(k, 0, linha);
            grade.add(v, 1, linha);
            linha++;
        }
        VBox raiz = new VBox(14, titulo(titulo), grade);
        raiz.setPadding(new Insets(20));
        raiz.getStyleClass().add("fundo");
        ScrollPane sp = rolavel(raiz);
        Stage janela = new Stage();
        janela.initOwner(dono);
        janela.setTitle(titulo);
        Scene cena = new Scene(sp, 560, 520);
        if (dono != null && dono.getScene() != null) cena.getStylesheets().setAll(dono.getScene().getStylesheets());
        janela.setScene(cena);
        janela.show();
    }
}
