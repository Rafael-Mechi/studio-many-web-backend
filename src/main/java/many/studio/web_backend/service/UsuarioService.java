package many.studio.web_backend.service;

import many.studio.web_backend.entity.*;
import many.studio.web_backend.exception.EntityNotFoundException;
import many.studio.web_backend.config.GerenciadorTokenJwt;
import many.studio.web_backend.dto.config.MeuPerfilUpdateRequest;
import many.studio.web_backend.dto.usuario.*;
import many.studio.web_backend.mapper.config.MeuPerfilMapper;
import many.studio.web_backend.exception.EntityConflictException;
import many.studio.web_backend.exception.ForbiddenException;
import many.studio.web_backend.mapper.UsuarioMapper;
import many.studio.web_backend.repository.*;
import many.studio.web_backend.service.helper.AgendamentoHelper;
import many.studio.web_backend.strategy.UsuarioCriacaoStrategy;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;


import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Service
public class UsuarioService {

    private final PasswordEncoder passwordEncoder;
    private final UsuarioRepository usuarioRepository;
    private final PerfilRepository perfilRepository;
    private final GerenciadorTokenJwt gerenciadorTokenJwt;
    private final AuthenticationManager authenticationManager;
    private final List<UsuarioCriacaoStrategy> strategies;
    private final ClienteRepository clienteRepository;
    private final ProfissionalRepository profissionalRepository;
    private final AgendamentoRepository agendamentoRepository;
    private final ServicoRepository servicoRepository;
    private final AnamneseClienteRepository anamneseClienteRepository;
    private final PagamentoRepository pagamentoRepository;
    private final AgendamentoHelper agendamentoHelper;
    private final GoogleLoginService googleLoginService;
    private final ArmazenamentoImagemService armazenamentoImagemService;
    private final BloqueioRepository bloqueioRepository;

    public UsuarioService(PasswordEncoder passwordEncoder, UsuarioRepository usuarioRepository, PerfilRepository perfilRepository, GerenciadorTokenJwt gerenciadorTokenJwt, AuthenticationManager authenticationManager, List<UsuarioCriacaoStrategy> strategies, ClienteRepository clienteRepository, ProfissionalRepository profissionalRepository, AgendamentoRepository agendamentoRepository, ServicoRepository servicoRepository, AnamneseClienteRepository anamneseClienteRepository, PagamentoRepository pagamentoRepository, AgendamentoHelper agendamentoHelper, GoogleLoginService googleLoginService, ArmazenamentoImagemService armazenamentoImagemService, BloqueioRepository bloqueioRepository) {
        this.passwordEncoder = passwordEncoder;
        this.usuarioRepository = usuarioRepository;
        this.perfilRepository = perfilRepository;
        this.gerenciadorTokenJwt = gerenciadorTokenJwt;
        this.authenticationManager = authenticationManager;
        this.strategies = strategies;
        this.clienteRepository = clienteRepository;
        this.profissionalRepository = profissionalRepository;
        this.agendamentoRepository = agendamentoRepository;
        this.servicoRepository = servicoRepository;
        this.anamneseClienteRepository = anamneseClienteRepository;
        this.pagamentoRepository = pagamentoRepository;
        this.agendamentoHelper = agendamentoHelper;
        this.googleLoginService = googleLoginService;
        this.armazenamentoImagemService = armazenamentoImagemService;
        this.bloqueioRepository = bloqueioRepository;
    }

    public void criar(UsuarioCriacaoDto dto) {

        if (usuarioRepository.existsByEmail(dto.getEmail())) {
            throw new EntityConflictException("Usuário com email existente");
        }

        Perfil perfil = perfilRepository.findById(dto.getPerfilId())
                .orElseThrow(() ->
                        new EntityNotFoundException("Perfil não encontrado"));

        Usuario novoUsuario = UsuarioMapper.of(dto);

        novoUsuario.setPerfil(perfil);
        novoUsuario.setSenha(passwordEncoder.encode(dto.getSenha()));
        novoUsuario.setAtivo(true);
        novoUsuario.setCriadoEm(LocalDateTime.now());

        usuarioRepository.save(novoUsuario);

        UsuarioCriacaoStrategy strategy = strategies.stream()
                .filter(s -> s.suporta(dto.getPerfilId()))
                .findFirst()
                .orElseThrow(() ->
                        new IllegalArgumentException("Perfil inválido"));

        strategy.criarDadosComplementares(novoUsuario, dto);
    }

    public UsuarioTokenDto autenticar(Usuario usuario) {
        try {
            final UsernamePasswordAuthenticationToken credentials =
                    new UsernamePasswordAuthenticationToken(usuario.getEmail(), usuario.getSenha());

            final Authentication authentication = this.authenticationManager.authenticate(credentials);

            Usuario usuarioAutenticado = usuarioRepository.findByEmail(usuario.getEmail())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Email ou senha inválidos"));

            SecurityContextHolder.getContext().setAuthentication(authentication);

            final String token = gerenciadorTokenJwt.generateToken(authentication);

            // Retorna id + email + token — sem nome, pois não existe em 'usuarios'
            return UsuarioMapper.of(usuarioAutenticado, token);
        } catch (Exception ex) {
            System.err.println("[AUTENTICAR] Falha para " + usuario.getEmail() + ": " + ex);
            throw ex;
        }
    }

    /**
     * Autentica um usuario via Google Sign-In.
     *
     * <p>A credential (ID token) e validada pelo {@link GoogleLoginService}.
     * Se o e-mail ainda nao existir, um usuario cliente e criado
     * automaticamente com dados do Google (nome e foto) e valores seguros
     * para os campos ausentes (senha aleatoria inacessivel, telefone vazio).
     * Em seguida, o JWT/cookie authToken padrao e emitido.</p>
     */
    public UsuarioTokenDto autenticarComGoogle(String credential) {
        return emitirTokenGoogle(googleLoginService.verificar(credential));
    }

    public UsuarioTokenDto autenticarComGoogleCallback(String code, String redirectUri) {
        return emitirTokenGoogle(googleLoginService.trocarCodigo(code, redirectUri));
    }

    private UsuarioTokenDto emitirTokenGoogle(GoogleLoginService.GoogleLoginInfo info) {
        Optional<Usuario> existente = usuarioRepository.findByEmail(info.email());
        boolean novoUsuario = existente.isEmpty();
        Usuario usuario = existente.orElseGet(() -> criarUsuarioClienteGoogle(info));

        if (!Boolean.TRUE.equals(usuario.getAtivo())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuário inativo");
        }

        UsuarioDetalhesDto detalhes = new UsuarioDetalhesDto(
                usuario.getId(), usuario, usuario.getAtivo());

        Authentication authentication = new UsernamePasswordAuthenticationToken(
                detalhes, null, detalhes.getAuthorities());

        SecurityContextHolder.getContext().setAuthentication(authentication);

        final String token = gerenciadorTokenJwt.generateToken(authentication);

        UsuarioTokenDto dto = UsuarioMapper.of(usuario, token);
        dto.setNovoUsuario(novoUsuario);
        return dto;
    }

    /**
     * Cria usuario cliente a partir dos dados do Google.
     * Campos sem equivalente no token recebem valores seguros:
     * senha = UUID aleatorio (login por senha fica impossivel),
     * telefone = "" (coluna NOT NULL), documento = null.
     */
    private Usuario criarUsuarioClienteGoogle(GoogleLoginService.GoogleLoginInfo info) {
        Perfil perfilCliente = perfilRepository.findById(3L)
                .orElseThrow(() -> new EntityNotFoundException("Perfil de cliente não encontrado"));

        Usuario usuario = new Usuario();
        usuario.setEmail(info.email());
        usuario.setSenha(passwordEncoder.encode(UUID.randomUUID().toString()));
        usuario.setAtivo(true);
        usuario.setCriadoEm(LocalDateTime.now());
        usuario.setPerfil(perfilCliente);
        usuario = usuarioRepository.save(usuario);

        Cliente cliente = new Cliente();
        cliente.setNome(resolverNomeCliente(info));
        cliente.setTelefone("");
        cliente.setDocumento(null);
        cliente.setFotoUrl(armazenamentoImagemService.salvarImagemUsuarioRemota(info.fotoUrl()));
        cliente.setBloqueadoMotivo(null);
        cliente.setLgpdConsentimento(true);
        cliente.setUsuario(usuario);
        clienteRepository.save(cliente);

        return usuario;
    }

    /**
     * Nome do cliente: usa o claim "name" do Google; se ausente, usa a parte
     * local do e-mail. Trunca em 75 caracteres (limite da coluna).
     */
    private String resolverNomeCliente(GoogleLoginService.GoogleLoginInfo info) {
        String nome = info.nome() != null ? info.nome().trim() : "";
        if (nome.isEmpty()) {
            String email = info.email();
            int arroba = email.indexOf('@');
            nome = arroba > 0 ? email.substring(0, arroba) : email;
        }
        if (nome.length() > 75) {
            nome = nome.substring(0, 75);
        }
        return nome;
    }

    public void removerPorId(Long id) {
        if (!usuarioRepository.existsById(id)) {
            throw new EntityNotFoundException("Usuário não encontrado");
        }
        usuarioRepository.deleteById(id);
    }

    public void atualizarMeuPerfil(Long usuarioId, MeuPerfilUpdateRequest dto) {
        Optional<Profissional> profissionalOpt = profissionalRepository.findByUsuario_Id(usuarioId);
        if (profissionalOpt.isPresent()) {
            Profissional profissional = profissionalOpt.get();
            if (dto.getNome() != null && !dto.getNome().isBlank()) {
                profissional.setNome(validarNome(dto.getNome()));
            }
            if (dto.getTelefone() != null && !dto.getTelefone().isBlank()) {
                profissional.setTelefone(validarTelefone(dto.getTelefone()));
            }
            if (dto.getDocumento() != null && !dto.getDocumento().isBlank()) {
                profissional.setDocumento(validarDocumento(dto.getDocumento()));
            }
            aplicarFotoUrl(dto.getFotoUrl(), profissional::setFotoUrl);
            profissionalRepository.save(profissional);
            return;
        }

        Cliente cliente = clienteRepository.findByUsuario_Id(usuarioId)
                .orElseThrow(() -> new EntityNotFoundException("Dados de perfil não encontrados"));
        if (dto.getNome() != null && !dto.getNome().isBlank()) {
            cliente.setNome(validarNome(dto.getNome()));
        }
        if (dto.getTelefone() != null && !dto.getTelefone().isBlank()) {
            cliente.setTelefone(validarTelefone(dto.getTelefone()));
        }
        if (dto.getDocumento() != null && !dto.getDocumento().isBlank()) {
            cliente.setDocumento(validarDocumento(dto.getDocumento()));
        }
        aplicarFotoUrl(dto.getFotoUrl(), cliente::setFotoUrl);
        clienteRepository.save(cliente);
    }

    private String validarNome(String nome) {
        String limpo = nome.trim();
        if (limpo.length() < 3 || limpo.length() > 75) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nome deve ter entre 3 e 75 caracteres");
        }
        return limpo;
    }

    private String validarTelefone(String telefone) {
        String digitos = telefone.replaceAll("\\D", "");
        if (digitos.length() < 10 || digitos.length() > 11) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Telefone inválido");
        }
        return digitos;
    }

    private String validarDocumento(String documento) {
        String digitos = documento.replaceAll("\\D", "");
        if (digitos.length() != 11) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "CPF inválido");
        }
        return digitos;
    }

    private void aplicarFotoUrl(String fotoUrl, java.util.function.Consumer<String> setter) {
        if (fotoUrl != null) {
            setter.accept(fotoUrl.trim().isEmpty() ? null : fotoUrl.trim());
        }
    }

    public Usuario findById(Long id) {
        Optional<Usuario> usuarioOpt = usuarioRepository.findById(id);
        Usuario usuario = usuarioOpt.get();

        if(usuario == null){
            throw new EntityNotFoundException("Usuário não encontrado");
        }
        return usuario;
    }

    /**
     * Perfil do usuário logado (tela de configurações). Retorna
     * {@link MeuPerfilProfissionalResponse} para ADMIN/PROFISSIONAL e
     * {@link MeuPerfilClienteResponse} para CLIENTE. Os campos
     * {@code role}, {@code clienteId} e {@code clienteTelefone} são mantidos
     * porque o front os usa na sessão (navegação e fluxo de agendamento).
     */
    public Object buscarMeuPerfil(UsuarioDetalhesDto usuarioDetalhesDto){
        String role = usuarioDetalhesDto.getAuthorities()
                .stream()
                .findFirst()
                .map(authority -> authority.getAuthority())
                .orElse(null);

        Usuario usuario = usuarioRepository.findById(usuarioDetalhesDto.getId())
                .orElseThrow(() -> new EntityNotFoundException("Usuário não encontrado"));

        if (role != null && (role.equalsIgnoreCase("ROLE_ADMIN") || role.equalsIgnoreCase("ROLE_PROFISSIONAL"))) {
            Profissional profissional = profissionalRepository.findByUsuario_Id(usuarioDetalhesDto.getId())
                    .orElseThrow(() -> new EntityNotFoundException("Profissional não encontrado"));

            return MeuPerfilMapper.toProfissionalResponse(
                    usuario,
                    profissional,
                    role,
                    agendamentoRepository.findByProfissionalId(profissional.getId()).size(),
                    clienteRepository.findClientesByProfissionalUsuarioId(usuarioDetalhesDto.getId()).size());
        }

        Cliente cliente = clienteRepository.findByUsuario_Id(usuarioDetalhesDto.getId())
                .orElseThrow(() -> new EntityNotFoundException("Cliente não encontrado"));

        return MeuPerfilMapper.toClienteResponse(
                usuario,
                cliente,
                role,
                agendamentoRepository.findByClienteUsuarioId(usuarioDetalhesDto.getId()).size(),
                (int) anamneseClienteRepository.countByClienteId(cliente.getId()));
    }

    /**
     * Resumo da equipe para a tela de configurações: ADMIN vê o total de
     * clientes e funcionários ativos; PROFISSIONAL vê quantos clientes
     * ativos distintos já atendeu (agendamentos concluídos).
     */
    public ResumoEquipeDto resumoEquipe(Long usuarioId, String role) {
        if ("ROLE_ADMIN".equals(role)) {
            return new ResumoEquipeDto(
                    usuarioRepository.countByPerfilPerfilAndAtivoTrue("ROLE_PROFISSIONAL"),
                    usuarioRepository.countByPerfilPerfilAndAtivoTrue("ROLE_CLIENTE"),
                    null);
        }
        if ("ROLE_PROFISSIONAL".equals(role)) {
            return new ResumoEquipeDto(
                    null,
                    null,
                    agendamentoRepository.countClientesAtendidosAtivosPorUsuarioProfissional(usuarioId));
        }
        throw new ForbiddenException("Você não tem permissão para acessar esse recurso");
    }

    public List<ClienteResponse> getClientes(Long id, String role) {
        List<ClienteResponse> clienteResponses = new ArrayList<>();

        List<Cliente> clientesAlvo;
        Long usuarioIdFiltro;

        if (role.equals("ROLE_CLIENTE")) {
            throw new ForbiddenException("Você não tem permissão para acessar esse recurso");

        } else if (role.equals("ROLE_ADMIN")) {
            clientesAlvo = clienteRepository.findAll();
            usuarioIdFiltro = null;

        } else if (role.equals("ROLE_PROFISSIONAL")) {
            clientesAlvo = clienteRepository.findClientesByProfissionalUsuarioId(id);
            usuarioIdFiltro = id;

        } else {
            throw new IllegalArgumentException("Role inválida: " + role);
        }

        for (Cliente c : clientesAlvo) {
            ClienteResponse clienteResponse = new ClienteResponse();
            Optional<Usuario> u = clienteRepository.findUsuarioByClienteId(c.getId());

            clienteResponse.setId(c.getId());
            clienteResponse.setNome(c.getNome());
            clienteResponse.setEmail(u.get().getEmail());
            clienteResponse.setFotoUrl(c.getFotoUrl());
            clienteResponse.setClienteDesde(u.get().getCriadoEm().toLocalDate());
            clienteResponse.setContaAtiva(u.get().getAtivo());
            clienteResponse.setCpf(c.getDocumento());
            clienteResponse.setTelefone(c.getTelefone());
            clienteResponse.setQtdNoShows(
                    agendamentoRepository
                            .findByClienteIdAndStatusAgendamentoEstado(
                                    c.getId(),
                                    StatusAgendamento.NO_SHOW,
                                    null
                            )
                            .size()
            );

            List<HistoricoAgendamentos> historicoAgendamentos =
                    agendamentoRepository.buscarHistoricoPorClienteEUsuarioProfissional(c.getId(), usuarioIdFiltro);

            clienteResponse.setHistoricoAgendamentos(historicoAgendamentos);

            clienteResponse.setTotalGasto(
                    agendamentoHelper.calcularTotalGasto(c.getId(), usuarioIdFiltro)
            );

            Optional<HistoricoAgendamentos> ultimoAtendimentoRealizado = historicoAgendamentos.stream()
                    .filter(h -> "concluido".equalsIgnoreCase(h.getStatus())
                            || "em atendimento".equalsIgnoreCase(h.getStatus()))
                    .findFirst();

            clienteResponse.setUltimaVisita(
                    ultimoAtendimentoRealizado.map(h -> h.getDataHora().toLocalDate()).orElse(null)
            );

            clienteResponses.add(clienteResponse);
        }

        return clienteResponses;
    }

    public List<ProfissionalResponse> getProfissionais(Long id, String role) {
        List<ProfissionalResponse> profissionalResponses = new ArrayList<>();
        List<Profissional> profissionais;

        if (role.equals("ROLE_CLIENTE") || role.equals("ROLE_PROFISSIONAL")) {
            throw new ForbiddenException("Você não tem permissão para acessar esse recurso");
        } else if (role.equals("ROLE_ADMIN")){
            profissionais = profissionalRepository.findAll();
        } else {
            throw new IllegalArgumentException("Role inválida: " + role);
        }

        LocalDateTime agora = LocalDateTime.now();
        Map<Long, Bloqueio> bloqueioAtivoPorProfissional = new HashMap<>();
        for (Bloqueio bloqueio : bloqueioRepository.findAll()) {
            if (bloqueio.getProfissional() == null
                    || bloqueio.getInicio() == null
                    || bloqueio.getFim() == null
                    || agora.isBefore(bloqueio.getInicio())
                    || agora.isAfter(bloqueio.getFim())) {
                continue;
            }
            bloqueioAtivoPorProfissional.putIfAbsent(bloqueio.getProfissional().getId(), bloqueio);
        }

        for (Profissional p : profissionais){
            ProfissionalResponse profissionalResponse = new ProfissionalResponse();

            profissionalResponse.setId(p.getId());
            profissionalResponse.setNome(p.getNome());
            profissionalResponse.setTelefone(p.getTelefone());
            profissionalResponse.setEmail(p.getUsuario().getEmail());
            profissionalResponse.setFotoUrl(p.getFotoUrl());

            List<String> categorias = agendamentoRepository.findCategoriasByProfissionalId(p.getId());
            String especialidade = categorias.isEmpty() ? null : String.join(", ", categorias);
            profissionalResponse.setEspecialidade(especialidade);

            Long qtdAgendamentos = agendamentoRepository.countAgendamentosConcluidosPorProfissional(p.getId());
            profissionalResponse.setQtdAgendamentos(qtdAgendamentos != null ? qtdAgendamentos.intValue() : 0);

            Bloqueio bloqueioAtivo = bloqueioAtivoPorProfissional.get(p.getId());
            profissionalResponse.setAusenteHoje(bloqueioAtivo != null);
            profissionalResponse.setMotivoAusencia(bloqueioAtivo != null ? bloqueioAtivo.getMotivo() : null);

            profissionalResponses.add(profissionalResponse);
        }

        return profissionalResponses;
    }
}
