package com.example.demo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Sistema de gerenciamento de financiamentos (GROWUP 2026.2).
 *
 * Permite simular financiamentos, submeter propostas para analise
 * automatica, gerar contrato e parcelas apos aprovacao, registrar
 * pagamentos e controlar inadimplencia (multa + juros de mora).
 */
@SpringBootApplication
@EnableScheduling
public class DemoApplication {

    public static void main(String[] args) {
        SpringApplication.run(DemoApplication.class, args);
    }
}
