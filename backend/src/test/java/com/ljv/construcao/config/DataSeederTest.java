package com.ljv.construcao.config;

import com.ljv.construcao.model.Usuario;
import com.ljv.construcao.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DataSeederTest {

    private final UsuarioRepository usuarios = mock(UsuarioRepository.class);
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);

    private void executar(String senhaConfigurada, String senhaNoBanco) {
        Usuario admin = null;
        if (senhaNoBanco != null) {
            admin = new Usuario();
            admin.setPassword(encoder.encode(senhaNoBanco));
        }
        when(usuarios.findByUsername("admin")).thenReturn(Optional.ofNullable(admin));
        DataSeeder seeder = new DataSeeder(usuarios, encoder, null);
        ReflectionTestUtils.setField(seeder, "senhaAdmin", senhaConfigurada);
        seeder.prepararAdmin();
    }

    private void verificarSenhaSalva(String senha) {
        ArgumentCaptor<Usuario> salvo = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarios).save(salvo.capture());
        assertTrue(encoder.matches(senha, salvo.getValue().getPassword()));
    }

    @Test
    void criaAdminComSenhaConfigurada() {
        executar("senha-bem-forte", null);
        verificarSenhaSalva("senha-bem-forte");
    }

    @Test
    void naoCriaAdminSemSenha() {
        executar("", null);
        verify(usuarios, never()).save(any());
    }

    @Test
    void trocaSenhaPadraoAntiga() {
        executar("senha-bem-forte", "admin123");
        verificarSenhaSalva("senha-bem-forte");
    }

    @Test
    void preservaSenhaEscolhidaPeloUsuario() {
        executar("senha-bem-forte", "escolhida-pelo-usuario");
        verify(usuarios, never()).save(any());
    }
}
