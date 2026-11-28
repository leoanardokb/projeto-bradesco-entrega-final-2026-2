package com.example.demo.auth;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SessaoAcessoRepository extends JpaRepository<SessaoAcesso, Long> {
    Optional<SessaoAcesso> findByTokenHash(String tokenHash);
    void deleteByTokenHash(String tokenHash);
    void deleteByUsuario_Id(Long usuarioId);
}
