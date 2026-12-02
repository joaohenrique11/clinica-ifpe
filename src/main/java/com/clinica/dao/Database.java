package com.clinica.dao;

import com.clinica.model.Pessoa;
import com.clinica.model.TipoPessoa;
import com.clinica.util.Config;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;

/** Acesso ao MySQL: conexões, transações e inicialização do esquema. */
public final class Database {
    private Database() {}

    @FunctionalInterface
    public interface Trabalho<T> {
        T executar(Connection c) throws SQLException;
    }

    public static Connection conectar() throws SQLException {
        return DriverManager.getConnection(Config.dbUrl(), Config.dbUser(), Config.dbPassword());
    }

    /** Executa o trabalho numa transação (commit em sucesso, rollback em falha). */
    public static <T> T transacao(Trabalho<T> trabalho) throws SQLException {
        try (Connection c = conectar()) {
            c.setAutoCommit(false);
            try {
                T r = trabalho.executar(c);
                c.commit();
                return r;
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }

    /** Cria tabelas (se necessário) e dados iniciais (usuário administrador e consultórios). */
    public static void inicializar() throws SQLException, IOException {
        try (Connection c = conectar(); Statement st = c.createStatement()) {
            String script;
            try (InputStream in = Database.class.getResourceAsStream("/db/schema.sql")) {
                if (in == null) throw new IOException("db/schema.sql não encontrado");
                script = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
            StringBuilder sem = new StringBuilder();
            for (String linha : script.split("\\R")) {
                if (!linha.trim().startsWith("--")) sem.append(linha).append('\n');
            }
            for (String comando : sem.toString().split(";")) {
                if (!comando.isBlank()) st.execute(comando);
            }
            semear(c, st);
        }
    }

    private static void semear(Connection c, Statement st) throws SQLException {
        try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM Consultorio")) {
            rs.next();
            if (rs.getInt(1) == 0) {
                st.executeUpdate("INSERT INTO Consultorio (Sala) VALUES ('Sala 1'), ('Sala 2'), ('Sala 3')");
            }
        }
        boolean semUsuarios;
        try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM Usuario")) {
            rs.next();
            semUsuarios = rs.getInt(1) == 0;
        }
        if (semUsuarios) {
            Pessoa admin = new Pessoa(TipoPessoa.ATENDENTE);
            admin.cpf = "52998224725";
            admin.nome = "Administrador";
            admin.dataNascimento = LocalDate.of(1990, 1, 1);
            admin.telefones = "(81) 3000-0000";
            admin.endereco = "Sede da clínica";
            admin.genero = "Prefiro não informar";
            new AtendenteDao().inserir(admin, "admin123");
        }
    }
}
