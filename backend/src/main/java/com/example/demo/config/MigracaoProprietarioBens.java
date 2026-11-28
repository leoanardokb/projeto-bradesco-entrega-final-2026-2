package com.example.demo.config;

import com.example.demo.auth.UsuarioRepository;
import com.example.demo.repository.BemRepository;
import com.example.demo.repository.FinanciamentoRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Nunca entrega o catalogo antigo a primeira pessoa que fizer login. */
@Component
public class MigracaoProprietarioBens implements ApplicationRunner {
    private final BemRepository bens;
    private final FinanciamentoRepository financiamentos;
    private final UsuarioRepository usuarios;

    public MigracaoProprietarioBens(BemRepository bens, FinanciamentoRepository financiamentos, UsuarioRepository usuarios) {
        this.bens=bens; this.financiamentos=financiamentos; this.usuarios=usuarios;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        for (var bem : bens.findByProprietarioIsNull()) {
            var cpfs=financiamentos.cpfsQueUtilizaramBem(bem.getId());
            if (cpfs.size()==1) usuarios.findByCpf(cpfs.get(0)).ifPresent(usuario -> {
                bem.setProprietario(usuario);
                bens.save(bem);
            });
            // Sem historico ou com varios titulares: preserva sem expor em nenhuma conta.
        }
    }
}
