package com.greca.estoque.acesso;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.time.LocalDateTime;

@Entity
public class Usuario {

    /** Depois de tantas senhas erradas seguidas, o login fica bloqueado por {@link #MINUTOS_BLOQUEIO}. */
    static final int MAX_TENTATIVAS = 5;
    static final int MINUTOS_BLOQUEIO = 15;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nome;

    @Column(nullable = false, unique = true, length = 40, updatable = false)
    private String login;

    @Column(name = "senha_hash", nullable = false, length = 100)
    private String senhaHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private Perfil perfil;

    @Column(nullable = false)
    private boolean ativo = true;

    @Column(name = "trocar_senha", nullable = false)
    private boolean trocarSenha = true;

    @Column(name = "tentativas_falhas", nullable = false)
    private int tentativasFalhas;

    @Column(name = "bloqueado_ate")
    private LocalDateTime bloqueadoAte;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm = LocalDateTime.now();

    /** Vai dentro do JWT. Ao mudar, todos os tokens já emitidos para este usuário deixam de valer. */
    @Column(name = "versao_token", nullable = false)
    private int versaoToken;

    protected Usuario() {
        // exigido pelo JPA
    }

    /** Novo usuário sempre começa com senha provisória (troca no primeiro login). */
    Usuario(String nome, String login, String senhaHash, Perfil perfil) {
        this.nome = nome;
        this.login = login;
        this.senhaHash = senhaHash;
        this.perfil = perfil;
    }

    void atualizar(String nome, Perfil perfil) {
        this.nome = nome;
        this.perfil = perfil;
    }

    /** Senha definida pelo administrador: o usuário precisa trocar no próximo login. */
    void definirSenhaProvisoria(String senhaHash) {
        this.senhaHash = senhaHash;
        this.trocarSenha = true;
        invalidarTokens();
        desbloquear();
    }

    /** Senha escolhida pelo próprio usuário. */
    void definirSenha(String senhaHash) {
        this.senhaHash = senhaHash;
        this.trocarSenha = false;
        invalidarTokens();
    }

    boolean estaBloqueado(LocalDateTime agora) {
        return bloqueadoAte != null && bloqueadoAte.isAfter(agora);
    }

    void registrarFalha(LocalDateTime agora) {
        tentativasFalhas++;
        if (tentativasFalhas >= MAX_TENTATIVAS) {
            bloqueadoAte = agora.plusMinutes(MINUTOS_BLOQUEIO);
            tentativasFalhas = 0;
        }
    }

    void desbloquear() {
        tentativasFalhas = 0;
        bloqueadoAte = null;
    }

    void ativar() {
        ativo = true;
    }

    void inativar() {
        ativo = false;
        invalidarTokens();
    }

    /** Derruba todos os logins deste usuário (sair, inativar, troca de senha). */
    void invalidarTokens() {
        versaoToken++;
    }

    public int getVersaoToken() {
        return versaoToken;
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public String getLogin() {
        return login;
    }

    String getSenhaHash() {
        return senhaHash;
    }

    public Perfil getPerfil() {
        return perfil;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public boolean isTrocarSenha() {
        return trocarSenha;
    }

    public LocalDateTime getBloqueadoAte() {
        return bloqueadoAte;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }
}
