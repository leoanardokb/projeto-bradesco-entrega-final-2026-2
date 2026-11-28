package com.example.demo.config;

import com.example.demo.service.DadosDemonstracaoService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(100)
@ConditionalOnProperty(name="app.demo.enabled",havingValue="true",matchIfMissing=true)
public class DadosDemonstracaoConfig implements ApplicationRunner {
    private final DadosDemonstracaoService dados;
    public DadosDemonstracaoConfig(DadosDemonstracaoService dados) { this.dados=dados; }
    @Override public void run(ApplicationArguments args) { dados.carregar(); }
}
