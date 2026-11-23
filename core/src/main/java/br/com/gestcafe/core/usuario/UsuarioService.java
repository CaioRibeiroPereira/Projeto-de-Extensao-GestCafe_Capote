package br.com.gestcafe.core.usuario;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.gestcafe.core.auditoria.AcaoAuditoria;
import br.com.gestcafe.core.auditoria.AuditoriaService;
import br.com.gestcafe.core.comum.RegraNegocioException;
import br.com.gestcafe.core.comum.UsuarioLogado;
import br.com.gestcafe.core.comum.Validacao;

/**
 * Regras de cadastro de usuários.
 *
 * <ul>
 *   <li>Só administradores criam, editam ou excluem usuários.</li>
 *   <li>E-mail único (sem diferenciar maiúsculas), senha com pelo menos 6 caracteres.</li>
 *   <li>Ninguém exclui o próprio usuário; sempre sobra pelo menos um administrador.</li>
 *   <li>Excluir é lógico: o registro continua no banco, marcado como excluído.</li>
 * </ul>
 */
@Service
@Transactional
public class UsuarioService {

    public static final int TAMANHO_MINIMO_SENHA = 6;
    static final String ENTIDADE = "Usuário";

    private final UsuarioRepository repositorio;
    private final PasswordEncoder codificador;
    private final Validacao validacao;
    private final AuditoriaService auditoria;
    private final UsuarioLogado usuarioLogado;

    public UsuarioService(UsuarioRepository repositorio, PasswordEncoder codificador, Validacao validacao,
            AuditoriaService auditoria, UsuarioLogado usuarioLogado) {
        this.repositorio = repositorio;
        this.codificador = codificador;
        this.validacao = validacao;
        this.auditoria = auditoria;
        this.usuarioLogado = usuarioLogado;
    }

    @Transactional(readOnly = true)
    public List<UsuarioResumo> listar() {
        return repositorio.findByExcluidoFalseOrderByNomeAsc().stream().map(UsuarioResumo::de).toList();
    }

    /** Ainda não existe nenhum usuário? (então o app abre o "primeiro acesso") */
    @Transactional(readOnly = true)
    public boolean nenhumUsuarioCadastrado() {
        return !repositorio.existsByExcluidoFalse();
    }

    /** Cria (id nulo) ou edita um usuário. */
    public UsuarioResumo salvar(UsuarioForm form) {
        exigirAdministrador();
        return form.id() == null ? criar(form, form.papel()) : editar(form);
    }

    /** Exclusão lógica, com as travas de segurança. */
    public void excluir(UUID id) {
        exigirAdministrador();
        Usuario usuario = buscar(id);
        if (usuarioLogado.id().filter(id::equals).isPresent()) {
            throw new RegraNegocioException("Você não pode excluir o próprio usuário.");
        }
        if (usuario.isAdmin() && repositorio.countByPapelAndExcluidoFalse(Papel.ADMIN) <= 1) {
            throw new RegraNegocioException("É preciso ter pelo menos um administrador.");
        }
        usuario.excluir();
        auditoria.registrar(AcaoAuditoria.EXCLUIU, ENTIDADE, id, "Excluiu o usuário " + usuario.getNome());
    }

    /**
     * Primeiro acesso: cria o primeiro administrador. Só funciona com o banco vazio
     * (é a única operação permitida sem ninguém logado). Use pelo {@link AutenticacaoService}.
     */
    public Usuario criarPrimeiroAdministrador(UsuarioForm form) {
        if (!nenhumUsuarioCadastrado()) {
            throw new RegraNegocioException("O primeiro acesso já foi feito. Entre com seu e-mail e senha.");
        }
        return repositorio.findById(criar(form, Papel.ADMIN).id()).orElseThrow();
    }

    // ------------------------------------------------------------------ Interno

    private UsuarioResumo criar(UsuarioForm formDigitado, Papel papel) {
        UsuarioForm form = limpar(formDigitado, papel);
        Map<String, String> erros = validacao.verificar(form);
        validarSenha(erros, form.senha(), form.confirmacaoSenha(), true);
        String email = form.email();
        if (!erros.containsKey(UsuarioForm.EMAIL) && repositorio.existsByEmailIgnoreCaseAndExcluidoFalse(email)) {
            erros.put(UsuarioForm.EMAIL, "Já existe um usuário com este e-mail.");
        }
        Validacao.exigirSemErros(erros);

        Usuario usuario = new Usuario(form.nome(), email, codificador.encode(form.senha()), papel);
        repositorio.save(usuario);
        auditoria.registrar(AcaoAuditoria.CRIOU, ENTIDADE, usuario.getId(), "Cadastrou o usuário " + usuario.getNome());
        return UsuarioResumo.de(usuario);
    }

    private UsuarioResumo editar(UsuarioForm formDigitado) {
        UsuarioForm form = limpar(formDigitado, formDigitado.papel());
        Usuario usuario = buscar(form.id());
        Map<String, String> erros = validacao.verificar(form);
        boolean trocarSenha = form.senha() != null && !form.senha().isEmpty();
        if (trocarSenha) {
            validarSenha(erros, form.senha(), form.confirmacaoSenha(), false);
        }
        String email = form.email();
        if (!erros.containsKey(UsuarioForm.EMAIL)
                && repositorio.existsByEmailIgnoreCaseAndExcluidoFalseAndIdNot(email, usuario.getId())) {
            erros.put(UsuarioForm.EMAIL, "Já existe um usuário com este e-mail.");
        }
        if (usuario.isAdmin() && form.papel() == Papel.COMUM
                && repositorio.countByPapelAndExcluidoFalse(Papel.ADMIN) <= 1) {
            erros.put(UsuarioForm.PAPEL, "É preciso ter pelo menos um administrador.");
        }
        Validacao.exigirSemErros(erros);

        usuario.setNome(form.nome());
        usuario.setEmail(email);
        usuario.setPapel(form.papel());
        if (trocarSenha) {
            usuario.setSenhaHash(codificador.encode(form.senha()));
        }
        auditoria.registrar(AcaoAuditoria.EDITOU, ENTIDADE, usuario.getId(), "Editou o usuário " + usuario.getNome());
        return UsuarioResumo.de(usuario);
    }

    private Usuario buscar(UUID id) {
        return repositorio.findByIdAndExcluidoFalse(Objects.requireNonNull(id))
                .orElseThrow(() -> new RegraNegocioException("Este usuário não existe mais. Atualize a lista."));
    }

    private void exigirAdministrador() {
        if (!usuarioLogado.isAdmin()) {
            throw new RegraNegocioException("Somente administradores podem gerenciar usuários.");
        }
    }

    /** Regras de senha (reaproveitadas na recuperação de senha). */
    static void validarSenha(Map<String, String> erros, String senha, String confirmacao, boolean obrigatoria) {
        if (senha == null || senha.isEmpty()) {
            if (obrigatoria) {
                erros.putIfAbsent(UsuarioForm.SENHA, "Informe uma senha.");
            }
            return;
        }
        if (senha.length() < TAMANHO_MINIMO_SENHA) {
            erros.putIfAbsent(UsuarioForm.SENHA,
                    "A senha precisa ter pelo menos " + TAMANHO_MINIMO_SENHA + " caracteres.");
        }
        if (!senha.equals(confirmacao)) {
            erros.putIfAbsent(UsuarioForm.CONFIRMACAO, "As senhas não conferem. Digite a mesma senha duas vezes.");
        }
    }

    static String normalizarEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    /**
     * Limpa o que foi digitado ANTES de validar: espaços sobrando no nome e no e-mail
     * (comum ao copiar e colar) e e-mail em minúsculas. A senha fica exatamente como digitada.
     */
    private static UsuarioForm limpar(UsuarioForm form, Papel papel) {
        String nome = form.nome() == null ? null : form.nome().trim().replaceAll("\\s+", " ");
        return new UsuarioForm(form.id(), nome, normalizarEmail(form.email()), papel,
                form.senha(), form.confirmacaoSenha());
    }
}
