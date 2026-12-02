package com.clinica.ui;

import com.clinica.App;
import com.clinica.model.Consulta;
import com.clinica.model.Exame;
import com.clinica.model.Pessoa;
import com.clinica.model.Prescricao;
import com.clinica.model.UsuarioLogado;
import com.clinica.util.Fmt;
import com.clinica.util.Validacao;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.util.List;
import javafx.stage.FileChooser;
import javafx.stage.Window;

/** Geração dos documentos digitais (receita e pedido de exames) em HTML, prontos para imprimir ou salvar em PDF. */
final class Documentos {
    private Documentos() {}

    static String receita(Pessoa pac, Consulta c, UsuarioLogado med, List<Prescricao> itens) {
        StringBuilder sb = new StringBuilder();
        sb.append("<ol>");
        for (Prescricao p : itens) {
            sb.append("<li><b>").append(esc(p.medicamento())).append("</b> — ").append(esc(p.dosagem()));
            if (p.posologia() != null && !p.posologia().isBlank()) sb.append("<br><i>").append(esc(p.posologia())).append("</i>");
            sb.append("</li>");
        }
        sb.append("</ol>");
        return pagina("Receita médica", pac, c, med, sb.toString());
    }

    static String pedidoExames(Pessoa pac, Consulta c, UsuarioLogado med, List<Exame> itens) {
        StringBuilder sb = new StringBuilder("<ol>");
        for (Exame e : itens) {
            sb.append("<li><b>").append(esc(e.descricao())).append("</b> <small>(")
              .append(esc(e.tipo())).append(")</small></li>");
        }
        sb.append("</ol>");
        return pagina("Solicitação de exames", pac, c, med, sb.toString());
    }

    private static String pagina(String titulo, Pessoa pac, Consulta c, UsuarioLogado med, String corpo) {
        return "<!DOCTYPE html><html lang=\"pt-BR\"><head><meta charset=\"UTF-8\"><title>" + esc(titulo) + "</title>"
                + "<style>body{font-family:Arial,sans-serif;max-width:720px;margin:32px auto;color:#1f2933}"
                + "h1{color:#0f766e;border-bottom:2px solid #0f766e;padding-bottom:8px}"
                + ".dados{background:#f1f5f9;padding:12px 16px;border-radius:8px;line-height:1.6}"
                + "li{margin:10px 0}.ass{margin-top:60px;text-align:center}.ass div{border-top:1px solid #333;"
                + "width:320px;margin:0 auto 6px}small{color:#64748b}@media print{body{margin:0}}</style></head><body>"
                + "<h1>" + esc(titulo) + "</h1>"
                + "<div class=\"dados\"><b>Paciente:</b> " + esc(pac.nome) + "<br>"
                + "<b>CPF:</b> " + esc(Validacao.formatarCpf(pac.cpf)) + " &nbsp; <b>Nascimento:</b> " + Fmt.data(pac.dataNascimento) + "<br>"
                + "<b>Consulta:</b> #" + c.id() + " em " + Fmt.data(c.data()) + "</div>"
                + corpo
                + "<div class=\"ass\"><div></div><b>Dr(a). " + esc(med.nome()) + "</b><br>CRM " + esc(med.crm())
                + " — " + esc(med.especialidade()) + "<br><small>Documento emitido digitalmente em "
                + Fmt.dataHora(LocalDateTime.now()) + "</small></div></body></html>";
    }

    /** Pede onde salvar, grava o arquivo e tenta abri-lo no navegador padrão. */
    static void salvarEAbrir(Window dono, String nomeSugerido, String html) {
        FileChooser fc = new FileChooser();
        fc.setTitle("Salvar documento");
        fc.setInitialFileName(nomeSugerido);
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Documento HTML", "*.html"));
        File arquivo = fc.showSaveDialog(dono);
        if (arquivo == null) return;
        try {
            Files.writeString(arquivo.toPath(), html, StandardCharsets.UTF_8);
            if (App.hostServices() != null) App.hostServices().showDocument(arquivo.toURI().toString());
            Ui.info("Documento gerado em:\n" + arquivo.getAbsolutePath()
                    + "\n\nAbra no navegador e use Imprimir > Salvar como PDF, se desejar.");
        } catch (IOException e) {
            Ui.erro(e);
        }
    }

    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
