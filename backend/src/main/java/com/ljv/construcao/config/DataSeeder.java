package com.ljv.construcao.config;

import com.ljv.construcao.model.ConfiguracaoSite;
import com.ljv.construcao.model.Usuario;
import com.ljv.construcao.model.enums.PerfilUsuario;
import com.ljv.construcao.repository.ConfiguracaoSiteRepository;
import com.ljv.construcao.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Map;

@Configuration
@RequiredArgsConstructor
@Slf4j
public class DataSeeder {

    private static final String SENHA_PADRAO_ANTIGA = "admin123";

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final ConfiguracaoSiteRepository configuracaoSiteRepository;

    @Value("${app.dev.seed-data:true}")
    private boolean seedData;

    @Value("${app.admin.password:}")
    private String senhaAdmin;

    @Bean
    public CommandLineRunner ampliarFotoPerfil(JdbcTemplate jdbc) {
        return args -> {
            try {
                jdbc.execute("ALTER TABLE usuarios ALTER COLUMN foto_perfil TYPE TEXT");
            } catch (Exception e) {
                log.warn("Não foi possível ampliar a coluna da foto de perfil: {}", e.getMessage());
            }
        };
    }

    @Bean
    public CommandLineRunner seedDatabase() {
        return args -> {
            if (!seedData) return;

            prepararAdmin();

            // Configurações padrão da landing page
            Map<String, String> defaults = Map.ofEntries(
                Map.entry("hero_titulo_linha1", "Construímos"),
                Map.entry("hero_titulo_linha2", "o que você"),
                Map.entry("hero_titulo_linha3", "imaginou."),
                Map.entry("hero_subtitulo", "Qualidade, organização e compromisso em cada etapa — do projeto à entrega."),
                Map.entry("hero_tag", "LJV Construção — Desde 2014"),
                Map.entry("manifesto", "Não construímos apenas paredes e telhados. Construímos o espaço onde sua história acontece — com precisão, cuidado e o orgulho de quem assina cada metro quadrado."),
                Map.entry("stat_obras", "200"),
                Map.entry("stat_obras_label", "Obras entregues"),
                Map.entry("stat_anos", "10"),
                Map.entry("stat_anos_label", "Anos de experiência"),
                Map.entry("stat_satisfacao", "98"),
                Map.entry("stat_satisfacao_label", "Clientes satisfeitos"),
                Map.entry("stat_equipe", "50"),
                Map.entry("stat_equipe_label", "Profissionais qualificados"),
                Map.entry("contato_telefone", "(11) 9 9999-9999"),
                Map.entry("contato_email", "contato@ljvconstrucao.com.br"),
                Map.entry("contato_endereco", "São Paulo, SP — Brasil"),
                Map.entry("cta_titulo", "Pronto para começar?"),
                Map.entry("rodape_copy", "LJV Construção. Todos os direitos reservados."),
                Map.entry("empresa_nome", "LJV Construção"),
                Map.entry("empresa_slogan", "Construção"),
                Map.entry("empresa_cnpj", ""),
                Map.entry("empresa_ie", ""),
                Map.entry("empresa_crea", ""),
                Map.entry("empresa_responsavel", ""),
                Map.entry("empresa_logo", ""),
                Map.entry("relatorio_telefone", ""),
                Map.entry("relatorio_whatsapp", ""),
                Map.entry("relatorio_email", ""),
                Map.entry("relatorio_endereco", ""),
                Map.entry("relatorio_site", ""),
                Map.entry("relatorio_instagram", ""),
                Map.entry("relatorio_cabecalho_extra", ""),
                Map.entry("relatorio_titulo", "Orçamento"),
                Map.entry("relatorio_cargo_assinatura", "Responsável técnico"),
                Map.entry("relatorio_assinatura_cliente", "Assinatura do cliente"),
                Map.entry("relatorio_assinatura_empresa", ""),
                Map.entry("relatorio_rodape", "")
            );

            defaults.forEach((chave, valor) -> {
                if (!configuracaoSiteRepository.existsById(chave)) {
                    ConfiguracaoSite cfg = new ConfiguracaoSite();
                    cfg.setChave(chave);
                    cfg.setValor(valor);
                    configuracaoSiteRepository.save(cfg);
                }
            });
        };
    }

    /**
     * Cria o admin com a senha configurada. Se o banco ainda tiver a senha padrão antiga,
     * troca pela configurada. Uma senha escolhida pelo usuário nunca é alterada.
     */
    void prepararAdmin() {
        boolean semSenha = senhaAdmin == null || senhaAdmin.isBlank();
        Usuario admin = usuarioRepository.findByUsername("admin").orElse(null);

        if (admin == null) {
            if (semSenha) {
                log.warn("Usuário admin não criado: defina APP_ADMIN_PASSWORD.");
                return;
            }
            admin = new Usuario();
            admin.setUsername("admin");
            admin.setPassword(passwordEncoder.encode(senhaAdmin));
            admin.setNome("Administrador");
            admin.setEmail("admin@ljvconstrucao.com.br");
            admin.setPerfil(PerfilUsuario.ADMIN);
            admin.setAtivo(true);
            usuarioRepository.save(admin);
            log.info("Usuário admin criado.");
            return;
        }

        if (SENHA_PADRAO_ANTIGA.equals(senhaAdmin)
                || !passwordEncoder.matches(SENHA_PADRAO_ANTIGA, admin.getPassword())) {
            return;
        }
        if (semSenha) {
            log.warn("O admin ainda usa a senha padrão. Troque a senha ou defina APP_ADMIN_PASSWORD.");
            return;
        }
        admin.setPassword(passwordEncoder.encode(senhaAdmin));
        usuarioRepository.save(admin);
        log.info("Senha padrão do admin substituída pela configurada.");
    }
}
