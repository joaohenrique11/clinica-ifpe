package com.clinica.util;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Configurações: application.properties (classpath) -> arquivo externo -> variáveis de ambiente. */
public final class Config {
    /** Duração padrão de cada consulta, em minutos (a agenda é dividida nesses blocos). */
    public static final int DURACAO_CONSULTA_MIN = 30;

    private static final Properties PROPS = new Properties();

    static {
        try (InputStream in = Config.class.getResourceAsStream("/application.properties")) {
            if (in != null) PROPS.load(new java.io.InputStreamReader(in, StandardCharsets.UTF_8));
        } catch (IOException e) {
            System.err.println("Não foi possível ler application.properties: " + e.getMessage());
        }
        Path externo = Path.of("application.properties");
        if (Files.exists(externo)) {
            try (Reader r = Files.newBufferedReader(externo, StandardCharsets.UTF_8)) {
                PROPS.load(r);
            } catch (IOException e) {
                System.err.println("Não foi possível ler ./application.properties: " + e.getMessage());
            }
        }
    }

    private Config() {}

    private static String get(String chave, String env, String padrao) {
        String v = System.getenv(env);
        if (v != null && !v.isBlank()) return v;
        return PROPS.getProperty(chave, padrao);
    }

    public static String dbUrl() {
        return get("db.url", "CLINICA_DB_URL",
                "jdbc:mysql://localhost:3306/clinica?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true");
    }

    public static String dbUser() { return get("db.user", "CLINICA_DB_USER", "root"); }

    public static String dbPassword() { return get("db.password", "CLINICA_DB_PASSWORD", ""); }
}
