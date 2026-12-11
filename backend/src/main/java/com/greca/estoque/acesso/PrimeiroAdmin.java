package com.greca.estoque.acesso;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Banco sem nenhum usuário: cria o administrador "admin".
 * A senha vem da variável de ambiente ADMIN_SENHA_INICIAL; sem ela, é sorteada e aparece uma única vez no log.
 * Em qualquer caso é provisória: precisa ser trocada no primeiro login.
 */
@Component
public class PrimeiroAdmin implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(PrimeiroAdmin.class);
    private static final String LETRAS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";

    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final String senhaInicial;
    private final String arquivoSenha;

    public PrimeiroAdmin(UsuarioRepository usuarios, PasswordEncoder encoder,
                         @Value("${app.admin.senha-inicial:}") String senhaInicial,
                         @Value("${app.admin.arquivo-senha:}") String arquivoSenha) {
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.senhaInicial = senhaInicial;
        this.arquivoSenha = arquivoSenha;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (usuarios.count() > 0) {
            return;
        }
        boolean sorteada = senhaInicial.isBlank();
        String senha = sorteada ? sortear(12) : senhaInicial;
        usuarios.save(new Usuario("Administrador", "admin", encoder.encode(senha), Perfil.ADMIN));
        if (sorteada) {
            log.warn("""

                    ==================================================================
                      Primeiro acesso: criado o usuário "admin"
                      Senha provisória: {}
                      Entre com ela em http://localhost:5500 e troque a senha.
                    ==================================================================""", senha);
            gravarArquivo(senha);
        } else {
            log.warn("Primeiro acesso: criado o usuário \"admin\" com a senha de ADMIN_SENHA_INICIAL (troque no primeiro login).");
        }
    }

    /** Também deixa a senha sorteada num arquivo (pasta data, fora do Git), para quem não viu o log. */
    private void gravarArquivo(String senha) {
        if (arquivoSenha.isBlank()) {
            return;
        }
        try {
            Path arquivo = Path.of(arquivoSenha).toAbsolutePath().normalize();
            Files.createDirectories(arquivo.toAbsolutePath().getParent());
            Files.writeString(arquivo, """
                    Usuário: admin
                    Senha provisória: %s

                    Ela só vale para o primeiro login: o sistema pede para criar uma senha nova.
                    Depois disso, pode apagar este arquivo.
                    """.formatted(senha));
            log.warn("A senha provisória também foi gravada em {}", arquivo.toAbsolutePath());
        } catch (IOException e) {
            log.warn("Não deu para gravar a senha provisória em {}: {}", arquivoSenha, e.getMessage());
        }
    }

    private static String sortear(int tamanho) {
        SecureRandom aleatorio = new SecureRandom();
        StringBuilder sb = new StringBuilder(tamanho);
        for (int i = 0; i < tamanho; i++) {
            sb.append(LETRAS.charAt(aleatorio.nextInt(LETRAS.length())));
        }
        return sb.toString();
    }
}
