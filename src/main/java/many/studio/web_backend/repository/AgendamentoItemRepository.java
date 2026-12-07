package many.studio.web_backend.repository;

import jakarta.transaction.Transactional;
import many.studio.web_backend.entity.AgendamentoItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface AgendamentoItemRepository extends JpaRepository<AgendamentoItem, Long> {
    @Transactional
    void deleteByAgendamentoId(Long agendamentoId);

    @Query("""
            SELECT ai FROM AgendamentoItem ai
            JOIN ai.agendamento a
            WHERE a.profissional.id = :profissionalId
            """)
    List<AgendamentoItem> findByProfissionalId(@Param("profissionalId") Long profissionalId);


    @Query("""
            SELECT ai FROM AgendamentoItem  ai
            JOIN ai.agendamento a
             WHERE a.cliente.id = :clienteId
    """)
    List<AgendamentoItem> findByClienteId(@Param("clienteId") Long clienteId);

    List<AgendamentoItem> findByAgendamentoId(Long agendamentoId);

        @Query("""
        SELECT ai
        FROM AgendamentoItem ai
        WHERE ai.profissional.id = :profissionalId
        AND ai.agendamento.statusAgendamento.estado NOT IN ('cancelado', 'concluido', 'recusado', 'no-show', 'abandono comprovante')
        AND (ai.agendamento.statusAgendamento.estado <> 'aguardando sinal'
             OR ai.agendamento.criadoEm >= :limiteReserva)
        AND ai.canceladoEm IS NULL
    """)
        List<AgendamentoItem> findAgendamentosQueOcupamHorario(
                @Param("profissionalId") Long profissionalId,
                @Param("limiteReserva") LocalDateTime limiteReserva
        );

    @Query("""
            SELECT COUNT(ai)
            FROM AgendamentoItem ai
            JOIN ai.agendamento a
            WHERE ai.servico.id = :servicoId
              AND a.statusAgendamento.estado = 'concluido'
              AND ai.canceladoEm IS NULL
            """)
    long countConcluidosPorServicoId(@Param("servicoId") Long servicoId);

    @Query("""
        SELECT ai
        FROM AgendamentoItem ai
        JOIN ai.agendamento a
        WHERE ai.canceladoEm IS NULL
          AND ai.lembrete48hEm IS NULL
          AND ai.inicioAtendimento BETWEEN :inicio AND :fim
          AND a.statusAgendamento.estado NOT IN ('cancelado', 'concluido', 'recusado', 'no-show', 'abandono comprovante')
    """)
    List<AgendamentoItem> findSessoesParaLembrete48h(
            @Param("inicio") java.time.LocalDateTime inicio,
            @Param("fim") java.time.LocalDateTime fim
    );
}
