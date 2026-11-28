package com.example.demo;

import com.example.demo.config.CompatibilidadeBancoH2;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import static org.junit.jupiter.api.Assertions.*;

class CompatibilidadeBancoH2Test {
    @Test
    void ampliaCategoriaSemModificarOsBensAntigosEPermiteReiniciar() throws Exception {
        var fonte = new DriverManagerDataSource("jdbc:h2:mem:compatibilidade;DB_CLOSE_DELAY=-1", "sa", "");
        try (var conexao = fonte.getConnection(); var comando = conexao.createStatement()) {
            comando.execute("CREATE TABLE BEM (ID BIGINT PRIMARY KEY, CATEGORIA ENUM('IMOVEL','VEICULO') NOT NULL)");
            comando.execute("INSERT INTO BEM VALUES (1,'IMOVEL'),(2,'VEICULO')");
            var migracao = new CompatibilidadeBancoH2(fonte);
            migracao.atualizarCategorias();
            migracao.atualizarCategorias();
            comando.execute("INSERT INTO BEM VALUES (3,'OUTROS')");
            try (var registros = comando.executeQuery("SELECT CATEGORIA FROM BEM ORDER BY ID")) {
                for (String esperado : new String[]{"IMOVEL", "VEICULO", "OUTROS"}) {
                    assertTrue(registros.next());
                    assertEquals(esperado, registros.getString(1));
                }
                assertFalse(registros.next());
            }
        }
    }
}
