package com.example.demo.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.example.demo.exception.RegraNegocioException;

@Service
public class AuthService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Duration DURACAO_SESSAO = Duration.ofHours(12);
    private static final Duration TEMPO_BLOQUEIO = Duration.ofMinutes(15);
    private static final String ERRO_LOGIN = "Credenciais invalidas ou acesso temporariamente bloqueado.";

    private final UsuarioRepository usuarios;
    private final SessaoAcessoRepository sessoes;
    private final PasswordHasher hasher;
    private final com.example.demo.service.DemoSessaoService demonstracao;

    public AuthService(UsuarioRepository usuarios, SessaoAcessoRepository sessoes, PasswordHasher hasher, com.example.demo.service.DemoSessaoService demonstracao) {
        this.usuarios = usuarios;
        this.sessoes = sessoes;
        this.hasher = hasher;
        this.demonstracao = demonstracao;
    }

    @Transactional
    public UsuarioResponse cadastrar(CadastroRequest request) {
        String nome = request.nome().trim().replaceAll("\\s+", " ");
        if (nome.split(" ").length < 2 || nome.codePoints().filter(Character::isLetter).count() < 3) {
            throw new RegraNegocioException("Informe nome e sobrenome validos.");
        }
        String email = normalizarEmail(request.email());
        if (email.contains(" ") || !email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new RegraNegocioException("Informe um endereco de e-mail valido.");
        }
        String cpf = request.cpf().replaceAll("\\D", "");
        if (request.dataNascimento().isAfter(LocalDate.now().minusYears(18))) {
            throw new RegraNegocioException("O cadastro exige idade minima de 18 anos.");
        }
        if (request.dataNascimento().isBefore(LocalDate.now().minusYears(120))) {
            throw new RegraNegocioException("Data de nascimento invalida (limite de 120 anos).");
        }
        if (!request.senha().equals(request.confirmarSenha())) {
            throw new RegraNegocioException("A confirmacao da senha nao confere.");
        }
        if (request.senha().length() < 10 || request.senha().length() > 72 ||
                !request.senha().matches("(?s).*\\p{L}.*") || !request.senha().matches("(?s).*\\d.*")) {
            throw new RegraNegocioException("Senha deve ter 10 a 72 caracteres, com letras e numeros.");
        }
        if (usuarios.existsByEmail(email)) {
            throw new RegraNegocioException("Este e-mail ja esta cadastrado.");
        }
        if (usuarios.existsByCpf(cpf)) {
            throw new RegraNegocioException("Este CPF ja esta associado a uma conta.");
        }
        Usuario usuario = new Usuario();
        usuario.setNome(nome);
        usuario.setEmail(email);
        usuario.setCpf(cpf);
        usuario.setDataNascimento(request.dataNascimento());
        usuario.setTelefone(normalizarTelefone(request.telefone()));
        usuario.setSenhaHash(hasher.gerarHash(request.senha()));
        try {
            return UsuarioResponse.de(usuarios.saveAndFlush(usuario));
        } catch (DataIntegrityViolationException ex) {
            throw new RegraNegocioException("E-mail ou CPF ja cadastrado.");
        }
    }

    @Transactional(noRollbackFor = AutenticacaoException.class)
    public LoginResponse entrar(LoginRequest request) {
        String email = normalizarEmail(request.email());
        Usuario usuario = usuarios.findByEmail(email)
                .orElseThrow(() -> new AutenticacaoException(ERRO_LOGIN));
        Instant agora = Instant.now();
        if (usuario.getBloqueadoAte() != null && usuario.getBloqueadoAte().isAfter(agora)) {
            throw new AutenticacaoException(ERRO_LOGIN);
        }
        if (!hasher.conferir(request.senha(), usuario.getSenhaHash())) {
            int tentativas = usuario.getTentativasFalhas() + 1;
            usuario.setTentativasFalhas(tentativas);
            if (tentativas >= 5) {
                usuario.setBloqueadoAte(agora.plus(TEMPO_BLOQUEIO));
                usuario.setTentativasFalhas(0);
            }
            usuarios.save(usuario);
            // noRollbackFor em entrar() persiste o contador mesmo quando retorna 401.
            throw new AutenticacaoException(ERRO_LOGIN);
        }
        // Somente a conta demonstrativa tem um acesso ativo e um exemplo reiniciado por login.
        if (demonstracao.contaDemonstrativa(usuario)) {
            usuario = usuarios.bloquearPorId(usuario.getId()).orElseThrow();
            sessoes.deleteByUsuario_Id(usuario.getId());
            sessoes.flush();
            demonstracao.restaurar(usuario);
        }
        usuario.setTentativasFalhas(0);
        usuario.setBloqueadoAte(null);
        usuarios.save(usuario);

        byte[] aleatorio = new byte[32];
        RANDOM.nextBytes(aleatorio);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(aleatorio);
        SessaoAcesso sessao = new SessaoAcesso();
        sessao.setTokenHash(hashToken(token));
        sessao.setUsuario(usuario);
        sessao.setExpiraEm(agora.plus(DURACAO_SESSAO));
        sessoes.save(sessao);
        return new LoginResponse(token, UsuarioResponse.de(usuario));
    }

    @Transactional(readOnly = true)
    public UsuarioResponse identificar(String token) {
        if (token == null || !token.matches("^[a-zA-Z0-9_-]{43}$")) {
            throw new AutenticacaoException("Faca login para continuar.");
        }
        SessaoAcesso sessao = sessoes.findByTokenHash(hashToken(token))
                .orElseThrow(() -> new AutenticacaoException("Sessao invalida. Faca login novamente."));
        if (!sessao.getExpiraEm().isAfter(Instant.now())) {
            throw new AutenticacaoException("Sessao expirada. Faca login novamente.");
        }
        return UsuarioResponse.de(sessao.getUsuario());
    }

    @Transactional
    public void sair(String token) {
        if (token != null && token.matches("^[a-zA-Z0-9_-]{43}$")) {
            sessoes.deleteByTokenHash(hashToken(token));
        }
    }

    public static String obterToken(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) return null;
        return authorization.substring(7).trim();
    }

    public static String normalizarTelefone(String telefone) {
        String valor = telefone == null ? "" : telefone.replaceAll("\\D", "");
        if (valor.isEmpty()) return null;
        if (!valor.matches("[1-9][0-9]{9,10}")) throw new RegraNegocioException("Informe telefone com DDD e 10 ou 11 digitos.");
        return valor;
    }

    private static String normalizarEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    private static String hashToken(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.US_ASCII)));
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 nao disponivel", e);
        }
    }
}
