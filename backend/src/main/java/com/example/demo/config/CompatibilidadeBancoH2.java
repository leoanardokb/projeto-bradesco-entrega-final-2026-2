package com.example.demo.config;

import java.sql.SQLException;
import javax.sql.DataSource;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** O ddl-auto=update do Hibernate nao amplia ENUMs nativos ja existentes no H2. */
@Component
public class CompatibilidadeBancoH2 implements ApplicationRunner {
    private final DataSource dataSource;

    public CompatibilidadeBancoH2(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments args) throws SQLException {
        atualizarCategorias();
    }

    public void atualizarCategorias() throws SQLException {
        try (var conexao = dataSource.getConnection()) {
            if (!"H2".equals(conexao.getMetaData().getDatabaseProductName())) return;
            try (var consulta = conexao.prepareStatement("""
                    SELECT VALUE_NAME FROM INFORMATION_SCHEMA.ENUM_VALUES
                    WHERE OBJECT_SCHEMA = CURRENT_SCHEMA AND OBJECT_NAME = 'BEM'
                    ORDER BY VALUE_ORDINAL
                    """)) {
                var valores = new java.util.ArrayList<String>();
                try (var resultado = consulta.executeQuery()) {
                    while (resultado.next()) valores.add(resultado.getString(1));
                }
                if (valores.isEmpty() || valores.contains("OUTROS")) return;
                // Mantem a ordem e os nomes antigos; adiciona somente o novo valor.
                valores.add("OUTROS");
                String enumSql = valores.stream().map(v -> "'" + v.replace("'", "''") + "'")
                        .collect(java.util.stream.Collectors.joining(","));
                try (var comando = conexao.createStatement()) {
                    comando.execute("ALTER TABLE BEM ALTER COLUMN CATEGORIA ENUM(" + enumSql + ") NOT NULL");
                }
            }
        }
    }
}
