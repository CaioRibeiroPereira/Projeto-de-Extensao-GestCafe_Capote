package br.com.gestcafe.core.usuario;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.gestcafe.core.auditoria.AcaoAuditoria;
import br.com.gestcafe.core.auditoria.AuditoriaService;
import br.com.gestcafe.core.comum.RegraNegocioException;
import br.com.gestcafe.core.comum.Validacao;

/**
 * Entrada no sistema: login, primeiro acesso e recuperação de senha com o código.
 *
 * <p>Mensagens de erro de login são sempre genéricas ("E-mail ou senha incorretos"):
 * não revelamos se o e-mail existe.</p>
 */
@Service
@Transactional
public class AutenticacaoService {

    /** Chave do campo "código" no mapa de erros da recuperação de senha. */
    public static final String CAMPO_CODIGO = "codigo";

    private static final String MENSAGEM_LOGIN_INVALIDO = "E-mail ou senha incorretos.";

    private final UsuarioRepository repositorio;
    private final UsuarioService usuarioService;
    private final PasswordEncoder codificador;
    private final AuditoriaService auditoria;

    public AutenticacaoService(UsuarioRepository repositorio, UsuarioService usuarioService,
            PasswordEncoder codificador, AuditoriaService auditoria) {
        this.repositorio = repositorio;
        this.usuarioService = usuarioService;
        this.codificador = codificador;
        this.auditoria = auditoria;
    }

    /** Resultado do primeiro acesso: o administrador criado e o código para anotar. */
    public record PrimeiroAcesso(UsuarioResumo usuario, String codigoRecuperacao) {
    }

    /** Confere e-mail e senha. */
    public UsuarioResumo entrar(String email, String senha) {
        Optional<Usuario> encontrado = repositorio.findByEmailIgnoreCaseAndExcluidoFalse(
                UsuarioService.normalizarEmail(email));
        if (encontrado.isEmpty() || senha == null || !codificador.matches(senha, encontrado.get().getSenhaHash())) {
            throw new RegraNegocioException(MENSAGEM_LOGIN_INVALIDO);
        }
        Usuario usuario = encontrado.get();
        auditoria.registrar(usuario.getId(), AcaoAuditoria.ENTROU, UsuarioService.ENTIDADE, usuario.getId(),
                usuario.getNome() + " entrou no sistema");
        return UsuarioResumo.de(usuario);
    }

    /** Registra a saída (o encerramento da sessão é feito pelo aplicativo). */
    public void sair(UUID usuarioId) {
        auditoria.registrar(usuarioId, AcaoAuditoria.SAIU, UsuarioService.ENTIDADE, usuarioId, "Saiu do sistema");
    }

    /** Cria o primeiro administrador e gera o código de recuperação de senha dele. */
    public PrimeiroAcesso criarPrimeiroAdministrador(UsuarioForm form) {
        Usuario admin = usuarioService.criarPrimeiroAdministrador(form);
        String codigo = novoCodigo(admin);
        return new PrimeiroAcesso(UsuarioResumo.de(admin), codigo);
    }

    /**
     * Esqueceu a senha: com o código de recuperação, define uma senha nova.
     * Um código novo é gerado (o antigo deixa de valer) e devolvido para anotar.
     */
    public String redefinirSenhaComCodigo(String email, String codigo, String novaSenha, String confirmacao) {
        Map<String, String> erros = new LinkedHashMap<>();
        Optional<Usuario> encontrado = repositorio.findByEmailIgnoreCaseAndExcluidoFalse(
                UsuarioService.normalizarEmail(email));
        boolean codigoConfere = encontrado
                .filter(u -> u.getCodigoRecuperacaoHash() != null)
                .filter(u -> codificador.matches(CodigoRecuperacao.normalizar(codigo), u.getCodigoRecuperacaoHash()))
                .isPresent();
        if (!codigoConfere) {
            erros.put(CAMPO_CODIGO, "E-mail ou código de recuperação incorretos.");
        }
        UsuarioService.validarSenha(erros, novaSenha, confirmacao, true);
        Validacao.exigirSemErros(erros);

        Usuario usuario = encontrado.orElseThrow();
        usuario.setSenhaHash(codificador.encode(novaSenha));
        String novoCodigo = novoCodigo(usuario);
        auditoria.registrar(usuario.getId(), AcaoAuditoria.REDEFINIU_SENHA, UsuarioService.ENTIDADE, usuario.getId(),
                usuario.getNome() + " redefiniu a senha com o código de recuperação");
        return novoCodigo;
    }

    private String novoCodigo(Usuario usuario) {
        String codigo = CodigoRecuperacao.gerar();
        usuario.setCodigoRecuperacaoHash(codificador.encode(CodigoRecuperacao.normalizar(codigo)));
        return codigo;
    }
}
