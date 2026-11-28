package com.example.demo.config;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Serve o front-end React/Next.js (exportado estaticamente em
 * src/main/resources/static) na mesma origem da API.
 *
 * O Next.js exporta cada rota como um arquivo index.html proprio dentro
 * de um diretorio com o nome da rota (ex.: /clientes -> clientes/index.html).
 * Em vez de depender da resolucao implicita de "index.html por diretorio"
 * do servidor de recursos estaticos do Spring (que nao e garantida dentro
 * de um JAR), cada rota conhecida do front e mapeada explicitamente aqui
 * para o seu arquivo — o "forward" e resolvido de novo pelo
 * DispatcherServlet e cai no handler de recursos estaticos, que serve o
 * arquivo exato sem ambiguidade.
 */
@Controller
public class FrontendRoutesController {

    @GetMapping({"/login", "/login/"})
    public String login() { return "forward:/login/index.html"; }

    @GetMapping({"/cadastro", "/cadastro/"})
    public String cadastro() { return "forward:/cadastro/index.html"; }

    @GetMapping("/")
    public String home() {
        return "forward:/index.html";
    }

    @GetMapping({"/clientes", "/clientes/"})
    public String clientes() {
        return "forward:/clientes/index.html";
    }

    @GetMapping({"/bens", "/bens/"})
    public String bens() {
        return "forward:/bens/index.html";
    }

    @GetMapping({"/simulacao", "/simulacao/"})
    public String simulacao() {
        return "forward:/simulacao/index.html";
    }

    @GetMapping({"/financiamentos", "/financiamentos/"})
    public String financiamentos() {
        return "forward:/financiamentos/index.html";
    }

    @GetMapping({"/financiamentos/detalhe", "/financiamentos/detalhe/"})
    public String financiamentoDetalhe() {
        return "forward:/financiamentos/detalhe/index.html";
    }
}
