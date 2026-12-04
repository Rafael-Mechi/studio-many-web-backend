package many.studio.web_backend.service;

import jakarta.transaction.Transactional;
import many.studio.web_backend.dto.profissional.*;
import many.studio.web_backend.entity.*;
import many.studio.web_backend.exception.EntityConflictException;
import many.studio.web_backend.exception.EntityNotFoundException;
import many.studio.web_backend.exception.ForbiddenException;
import many.studio.web_backend.mapper.profissional.ProfissionalDetalhesMapper;
import many.studio.web_backend.repository.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.util.*;

@Service
public class ProfissionalService {
    private final ProfissionalRepository profissionalRepository;
    private final PasswordEncoder passwordEncoder;
    private final UsuarioRepository usuarioRepository;
    private final ServicoProfissionalRepository servicoProfissionalRepository;
    private final ServicoRepository servicoRepository;
    private final DiasDeTrabalhoRepository diasDeTrabalhoRepository;
    private final ContaService contaService;

    public ProfissionalService(ProfissionalRepository profissionalRepository, PasswordEncoder passwordEncoder, UsuarioRepository usuarioRepository, ServicoProfissionalRepository servicoProfissionalRepository, ServicoRepository servicoRepository, DiasDeTrabalhoRepository diasDeTrabalhoRepository, ContaService contaService) {
        this.profissionalRepository = profissionalRepository;
        this.passwordEncoder = passwordEncoder;
        this.usuarioRepository = usuarioRepository;
        this.servicoProfissionalRepository = servicoProfissionalRepository;
        this.servicoRepository = servicoRepository;
        this.diasDeTrabalhoRepository = diasDeTrabalhoRepository;
        this.contaService = contaService;
    }

    @Transactional
    public ProfissionalResponseDto atualizarProfissional(Long profissionalId, ProfissionalUpdateDto dto) {
        Profissional profissional = profissionalRepository.findById(profissionalId)
                .orElseThrow(() -> new EntityNotFoundException("Profissional não encontrado"));

        profissional.setNome(dto.getNome());

        Usuario usuario = profissional.getUsuario();

        if (dto.getEmail() != null && !dto.getEmail().equals(usuario.getEmail())) {
            if (usuarioRepository.existsByEmail(dto.getEmail())) {
                throw new EntityConflictException("Email já cadastrado");
            }
            usuario.setEmail(dto.getEmail());
        }

        if(dto.getSenha() != null && !dto.getSenha().isBlank()) {
            usuario.setSenha(passwordEncoder.encode(dto.getSenha()));
        }

        List<ServicoProfissional> servicosRealizados = servicoProfissionalRepository.findAllByProfissionalId(profissionalId);
        List<String> nomeServicos = new ArrayList<>();

        for(ServicoProfissional servico : servicosRealizados) {
            nomeServicos.add(servico.getServico().getNome());
        }

        for(ServicoProfissional servico : servicosRealizados) {
            if(!dto.getServicos().contains(servico.getServico().getNome())) {
                servicoProfissionalRepository.delete(servico);
            }
        }

        for(String servico : dto.getServicos()) {
            if(!nomeServicos.contains(servico)) {
                if(!servicoRepository.existsByNome(servico)) {
                    throw new EntityNotFoundException("Serviço não encontrado");
                }

                Optional<Servico> servicoEncontrado = servicoRepository.findByNome(servico);
                ServicoProfissional servicoProfissional = new ServicoProfissional();
                servicoProfissional.setProfissional(profissional);
                servicoProfissional.setServico(servicoEncontrado
                        .orElseThrow(() -> new EntityNotFoundException("Serviço não encontrado")));

                servicoProfissionalRepository.save(servicoProfissional);
            }
        }

        atualizarDiasDeTrabalho(profissionalId, dto.getDiasDeTrabalho());

        profissionalRepository.save(profissional);

        return new ProfissionalResponseDto(
                profissional.getId(),
                profissional.getNome(),
                usuario.getEmail()
        );
    }

    @Transactional
    public void atualizarDiasDeTrabalho(
            Long profissionalId,
            List<ProfissionalUpdateDto.DiasDeTrabalhoDto> diasRecebidos
    ) {

        if (diasRecebidos == null) {
            return;
        }

        List<DiasDeTrabalho> cadastrados =
                diasDeTrabalhoRepository.findByProfissionalId(profissionalId);

        Map<String, DiasDeTrabalho> existentes = new HashMap<>();

        for (DiasDeTrabalho cadastrado : cadastrados) {
            String chave = chave(
                    cadastrado.getDiaDaSemana().name(),
                    cadastrado.getServico().getId()
            );
            existentes.put(chave, cadastrado);
        }

        Profissional profissional = profissionalRepository.findById(profissionalId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Profissional não encontrado."
                ));

        List<DiasDeTrabalho> paraSalvar = new ArrayList<>();
        Set<String> chavesRecebidas = new HashSet<>();

        for (ProfissionalUpdateDto.DiasDeTrabalhoDto dto : diasRecebidos) {
            if (dto.getDiaSemana() == null || dto.getServicoId() == null) {
                throw new IllegalArgumentException(
                        "Dia da semana e serviço são obrigatórios."
                );
            }

            DayOfWeek diaSemana = DayOfWeek.valueOf(
                    dto.getDiaSemana().trim().toUpperCase()
            );

            String chave = chave(diaSemana.name(), dto.getServicoId());

            if (!chavesRecebidas.add(chave)) {
                throw new IllegalArgumentException(
                        "Há horários duplicados para o mesmo serviço e dia."
                );
            }

            if (dto.getInicio() == null
                    || dto.getFim() == null
                    || !dto.getInicio().isBefore(dto.getFim())) {
                throw new IllegalArgumentException(
                        "O início do expediente deve ser anterior ao fim."
                );
            }

            Servico servico = servicoRepository.findById(dto.getServicoId())
                    .orElseThrow(() -> new EntityNotFoundException(
                            "Serviço não encontrado: " + dto.getServicoId()
                    ));

            DiasDeTrabalho horario = existentes.remove(chave);

            if (horario == null) {
                horario = new DiasDeTrabalho();
                horario.setProfissional(profissional);
                horario.setServico(servico);
                horario.setDiaDaSemana(diaSemana);
            }

            horario.setHoraInicio(dto.getInicio());
            horario.setHoraFim(dto.getFim());
            paraSalvar.add(horario);
        }


        diasDeTrabalhoRepository.deleteAll(existentes.values());


        diasDeTrabalhoRepository.saveAll(paraSalvar);
    }

    private String chave(String diaSemana, Long servicoId) {
        return diaSemana + ":" + servicoId;
    }

    @Transactional
    public void deletarProfissional(Long profissionalId) {
        Profissional profissional = profissionalRepository.findById(profissionalId)
                .orElseThrow(() -> new EntityNotFoundException("Profissional não encontrado"));

        contaService.desativarMinhaConta(profissional.getUsuario().getId());
    }

    public Profissional findByUsuarioId(Long id) {
        Optional<Profissional> profissionalOpt = profissionalRepository.findByUsuario_Id(id);

        if(profissionalOpt.isEmpty()){
            throw new EntityNotFoundException("Profissional não encontrado");
        }

        return profissionalOpt.get();

    }

    public ProfissionalDetalhesDto getDetalhesProfissionais(Long id, String role) {
        if(!role.equals("ROLE_ADMIN")) {
            throw new ForbiddenException("Você não tem permissão para acessar esse recurs");
        }

        if(!profissionalRepository.existsById(id)) {
            throw new EntityNotFoundException("Profissional não encontrado");
        }

        Profissional profissional = profissionalRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Profissional não encontrado"));

        List<ServicoProfissional> servicos = servicoProfissionalRepository.findAllByProfissionalId(id);
        List<String> servicosRealizados = new ArrayList<>();

        for(ServicoProfissional servico : servicos) {
            servicosRealizados.add(servico.getServico().getNome());
        }

        return ProfissionalDetalhesMapper.toResponse(profissional, servicosRealizados);
    }
}
