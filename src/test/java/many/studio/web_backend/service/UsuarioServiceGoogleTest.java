package many.studio.web_backend.service;

import many.studio.web_backend.config.GerenciadorTokenJwt;
import many.studio.web_backend.dto.usuario.UsuarioTokenDto;
import many.studio.web_backend.entity.Cliente;
import many.studio.web_backend.entity.Perfil;
import many.studio.web_backend.entity.Usuario;
import many.studio.web_backend.exception.BadRequestException;
import many.studio.web_backend.repository.ClienteRepository;
import many.studio.web_backend.repository.PerfilRepository;
import many.studio.web_backend.repository.UsuarioRepository;
import many.studio.web_backend.service.GoogleLoginService.GoogleLoginInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceGoogleTest {

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PerfilRepository perfilRepository;

    @Mock
    private ClienteRepository clienteRepository;

    @Mock
    private GerenciadorTokenJwt gerenciadorTokenJwt;

    @Mock
    private GoogleLoginService googleLoginService;

    @Mock
    private ArmazenamentoImagemService armazenamentoImagemService;

    @InjectMocks
    private UsuarioService usuarioService;

    private Perfil perfilCliente;
    private Usuario usuario;

    @BeforeEach
    void setUp() {
        perfilCliente = new Perfil();
        perfilCliente.setId(3L);
        perfilCliente.setPerfil("ROLE_CLIENTE");

        usuario = new Usuario();
        usuario.setId(1L);
        usuario.setEmail("cliente@gmail.com");
        usuario.setSenha("hash");
        usuario.setPerfil(perfilCliente);
        usuario.setAtivo(true);
    }

    @Test
    void autenticarComGoogle_deveEmitirTokenParaUsuarioExistente() {
        // given
        GoogleLoginInfo info = new GoogleLoginInfo(
                "cliente@gmail.com", "Cliente Google", "https://foto");

        when(googleLoginService.verificar("credential-valida"))
                .thenReturn(info);
        when(usuarioRepository.findByEmail("cliente@gmail.com"))
                .thenReturn(Optional.of(usuario));
        when(gerenciadorTokenJwt.generateToken(any()))
                .thenReturn("jwt-token");

        // when
        UsuarioTokenDto dto = usuarioService.autenticarComGoogle("credential-valida");

        // then
        assertEquals("jwt-token", dto.getToken());
        assertEquals(1L, dto.getUserId());
        assertEquals("cliente@gmail.com", dto.getEmail());
        assertEquals(false, dto.getNovoUsuario());

        verify(usuarioRepository, never()).save(any());
        verify(clienteRepository, never()).save(any());
    }

    @Test
    void autenticarComGoogle_deveCriarClienteQuandoEmailNaoExiste() {
        // given
        GoogleLoginInfo info = new GoogleLoginInfo(
                "novo@gmail.com", "Novo Cliente", "https://foto-novo");

        when(googleLoginService.verificar("credential-nova"))
                .thenReturn(info);
        when(usuarioRepository.findByEmail("novo@gmail.com"))
                .thenReturn(Optional.empty());
        when(perfilRepository.findById(3L))
                .thenReturn(Optional.of(perfilCliente));
        when(passwordEncoder.encode(anyString()))
                .thenReturn("hash-aleatorio");
        when(usuarioRepository.save(any(Usuario.class)))
                .thenAnswer(invocation -> {
                    Usuario salvo = invocation.getArgument(0);
                    salvo.setId(10L);
                    return salvo;
                });
        when(armazenamentoImagemService.salvarImagemUsuarioRemota("https://foto-novo"))
                .thenReturn("https://bucket.s3.us-east-1.amazonaws.com/usuarios/foto.jpg");
        when(gerenciadorTokenJwt.generateToken(any()))
                .thenReturn("jwt-token");

        // when
        UsuarioTokenDto dto = usuarioService.autenticarComGoogle("credential-nova");

        // then
        assertEquals("jwt-token", dto.getToken());
        assertEquals(10L, dto.getUserId());
        assertEquals("novo@gmail.com", dto.getEmail());
        assertEquals(true, dto.getNovoUsuario());

        ArgumentCaptor<Usuario> usuarioCaptor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(usuarioCaptor.capture());
        Usuario salvo = usuarioCaptor.getValue();
        assertEquals("novo@gmail.com", salvo.getEmail());
        assertEquals("hash-aleatorio", salvo.getSenha());
        assertEquals(true, salvo.getAtivo());
        assertEquals(perfilCliente, salvo.getPerfil());

        ArgumentCaptor<Cliente> clienteCaptor = ArgumentCaptor.forClass(Cliente.class);
        verify(clienteRepository).save(clienteCaptor.capture());
        Cliente cliente = clienteCaptor.getValue();
        assertEquals("Novo Cliente", cliente.getNome());
        assertEquals("", cliente.getTelefone());
        assertEquals("https://bucket.s3.us-east-1.amazonaws.com/usuarios/foto.jpg", cliente.getFotoUrl());
        assertEquals(true, cliente.getLgpdConsentimento());
        assertEquals(salvo, cliente.getUsuario());
    }

    @Test
    void autenticarComGoogle_deveUsarEmailQuandoNomeAusente() {
        // given
        GoogleLoginInfo info = new GoogleLoginInfo(
                "semnome@gmail.com", null, null);

        when(googleLoginService.verificar("credential-sem-nome"))
                .thenReturn(info);
        when(usuarioRepository.findByEmail("semnome@gmail.com"))
                .thenReturn(Optional.empty());
        when(perfilRepository.findById(3L))
                .thenReturn(Optional.of(perfilCliente));
        when(passwordEncoder.encode(anyString()))
                .thenReturn("hash-aleatorio");
        when(usuarioRepository.save(any(Usuario.class)))
                .thenAnswer(invocation -> {
                    Usuario salvo = invocation.getArgument(0);
                    salvo.setId(11L);
                    return salvo;
                });
        when(gerenciadorTokenJwt.generateToken(any()))
                .thenReturn("jwt-token");

        // when
        usuarioService.autenticarComGoogle("credential-sem-nome");

        // then
        ArgumentCaptor<Cliente> clienteCaptor = ArgumentCaptor.forClass(Cliente.class);
        verify(clienteRepository).save(clienteCaptor.capture());
        assertEquals("semnome", clienteCaptor.getValue().getNome());
    }

    @Test
    void autenticarComGoogle_devePropagarErroQuandoCredencialInvalida() {
        // given
        when(googleLoginService.verificar("credential-invalida"))
                .thenThrow(new BadRequestException("Credencial do Google inválida ou expirada"));

        // when / then
        assertThrows(BadRequestException.class,
                () -> usuarioService.autenticarComGoogle("credential-invalida"));

        verify(usuarioRepository, never()).findByEmail(any());
        verify(usuarioRepository, never()).save(any());
        verify(clienteRepository, never()).save(any());
    }

    @Test
    void autenticarComGoogle_deveRejeitarUsuarioInativo() {
        // given
        GoogleLoginInfo info = new GoogleLoginInfo(
                "inativo@gmail.com", "Inativo", null);
        usuario.setEmail("inativo@gmail.com");
        usuario.setAtivo(false);

        when(googleLoginService.verificar("credential-inativo"))
                .thenReturn(info);
        when(usuarioRepository.findByEmail("inativo@gmail.com"))
                .thenReturn(Optional.of(usuario));

        // when / then
        assertThrows(Exception.class,
                () -> usuarioService.autenticarComGoogle("credential-inativo"));

        verify(gerenciadorTokenJwt, never()).generateToken(any());
    }
}
