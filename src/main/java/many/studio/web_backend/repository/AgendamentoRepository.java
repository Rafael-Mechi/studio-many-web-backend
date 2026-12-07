package many.studio.web_backend.repository;

import many.studio.web_backend.dto.agendamento.ResumoAgendamento;
import many.studio.web_backend.dto.agendamento.TotalGastoItem;
import many.studio.web_backend.dto.agendamento.HorarioIndisponivelDto;
import many.studio.web_backend.dto.usuario.HistoricoAgendamentos;
import many.studio.web_backend.entity.Agendamento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface AgendamentoRepository extends JpaRepository<Agendamento, Long> {

    List<Agendamento> findByProfissionalId(@Param("profissionalId") Long profissionalId);

    @Query("""
        SELECT DISTINCT a
        FROM Agendamento a
        JOIN a.itens ai
        WHERE a.profissional.id = :profissionalId
          AND ai.inicioAtendimento > CURRENT_TIMESTAMP
          AND ai.canceladoEm IS NULL
          AND a.statusAgendamento.estado NOT IN ('cancelado', 'concluido', 'recusado', 'no-show', 'abandono comprovante')
    """)
    List<Agendamento> findFuturosAtivosByProfissionalId(@Param("profissionalId") Long profissionalId);

    @Query("""
        SELECT new many.studio.web_backend.dto.agendamento.HorarioIndisponivelDto(
            ai.inicioAtendimento,
            ai.fimAtendimento,
            p.nome,
            s.nome
        )
        FROM AgendamentoItem ai\s
        JOIN ai.agendamento a
        JOIN a.profissional p
        JOIN a.pacote pac
        JOIN pac.servico s
        JOIN a.statusAgendamento sa
        WHERE s.nome = :nomeServico
        AND sa.estado NOT IN ('cancelado', 'concluido', 'recusado', 'no-show', 'abandono comprovante')
        AND ai.canceladoEm IS NULL
    """)
    List<HorarioIndisponivelDto> buscarAgendamentosIndisponiveis(String nomeServico);

    @Query("""
        SELECT new many.studio.web_backend.dto.agendamento.HorarioIndisponivelDto(
            b.inicio,
            b.fim,
            p.nome,
            'BLOQUEIO'
        )
        FROM Bloqueio b
        JOIN b.profissional p
        WHERE EXISTS (
            SELECT sp.id
            FROM ServicoProfissional sp
            WHERE sp.profissional.id = p.id
            AND sp.servico.nome = :nomeServico
        )
    """)
    List<HorarioIndisponivelDto> buscarBloqueios(String nomeServico);

    @Query("""
        SELECT a
        FROM Agendamento a
        JOIN a.profissional p
        JOIN a.cliente c
        WHERE p.usuario.id = :usuarioId
        OR c.usuario.id = :usuarioId
    """)
    List<Agendamento> findByUsuarioId(Long usuarioId);

    List<Agendamento> findByClienteUsuarioId(Long id);

    List<Agendamento> findByProfissionalUsuarioId(Long id);

    @Query("""
    SELECT DISTINCT a
    FROM Agendamento a
    JOIN a.itens ai
    WHERE a.cliente.id = :clienteId
      AND a.statusAgendamento.estado = :estado
      AND (:usuarioId IS NULL OR ai.profissional.usuario.id = :usuarioId)
""")
    List<Agendamento> findByClienteIdAndStatusAgendamentoEstado(
            @Param("clienteId") Long clienteId,
            @Param("estado") String estado,
            @Param("usuarioId") Long usuarioId
    );

    @Query("""
    SELECT new many.studio.web_backend.dto.agendamento.ResumoAgendamento(
        a.id,
        ai.id,
        a.cliente.id,
        ai.inicioAtendimento,
        s.id, s.nome, s.preco, s.duracaoMinutos,
        cs.categoria,
        p.id, p.nome,
        prof.id, prof.usuario.email, prof.nome, prof.telefone, prof.fotoUrl,
        sa.estado,
        (SELECT COALESCE(SUM(pg.valor), 0) FROM Pagamento pg WHERE pg.agendamento = a AND pg.tipoPagamento.tipo = 'sinal' AND pg.statusPagamento.estado = 'pago'),
        a.sinalDevolvido,
        a.sinalDevolvidoEm,
        CASE WHEN ai.canceladoEm IS NOT NULL THEN true ELSE false END,
        p.totalSessoes
    )
    FROM Agendamento a
    JOIN AgendamentoItem ai ON ai.agendamento.id = a.id
    JOIN Servico s ON s.id = ai.servico.id
    JOIN CategoriaServico cs ON cs.id = s.categoriaServico.id
    JOIN Pacote p ON p.id = a.pacote.id
    JOIN Profissional prof ON prof.id = ai.profissional.id
    JOIN a.statusAgendamento sa
    WHERE a.cliente.id = :clienteId
      AND sa.estado <> 'abandono comprovante'
      AND (:usuarioId IS NULL OR prof.usuario.id = :usuarioId)
    ORDER BY ai.inicioAtendimento DESC
""")
    List<ResumoAgendamento> buscarResumoCliente(
            @Param("clienteId") Long clienteId,
            @Param("usuarioId") Long usuarioId
    );

    @Query("""
    SELECT COUNT(DISTINCT a)
    FROM Agendamento a
    JOIN AgendamentoItem ai ON ai.agendamento.id = a.id
    WHERE a.cliente.id = :clienteId
      AND a.statusAgendamento.estado IN :status
      AND ai.inicioAtendimento >= CURRENT_TIMESTAMP
      AND ai.canceladoEm IS NULL
      AND (:usuarioId IS NULL OR ai.profissional.usuario.id = :usuarioId)
""")
    Long countAgendamentosPendentes(
            @Param("clienteId") Long clienteId,
            @Param("status") List<String> status,
            @Param("usuarioId") Long usuarioId
    );

    @Query("""
    SELECT new many.studio.web_backend.dto.usuario.HistoricoAgendamentos(
        a.id,
        s.nome,
        ai.inicioAtendimento,
        p.nome,
        CASE WHEN ai.canceladoEm IS NOT NULL THEN 'cancelado' ELSE sa.estado END,
        s.preco,
        (SELECT COALESCE(SUM(pg.valor), 0) FROM Pagamento pg WHERE pg.agendamento = a AND pg.tipoPagamento.tipo = 'sinal' AND pg.statusPagamento.estado = 'pago')
    )
    FROM Agendamento a
    JOIN a.itens ai
    JOIN ai.servico s
    JOIN ai.profissional p
    JOIN a.statusAgendamento sa
    WHERE a.cliente.id = :clienteId
      AND sa.estado <> 'abandono comprovante'
      AND ai.inicioAtendimento <= CURRENT_TIMESTAMP
      AND (:usuarioId IS NULL OR p.usuario.id = :usuarioId)
    ORDER BY ai.inicioAtendimento DESC
""")
    List<HistoricoAgendamentos> buscarHistoricoPorClienteEUsuarioProfissional(
            @Param("clienteId") Long clienteId,
            @Param("usuarioId") Long usuarioId
    );

    @Query("""
    SELECT new many.studio.web_backend.dto.agendamento.TotalGastoItem(
        a.id,
        sa.estado,
        s.preco
    )
    FROM Agendamento a
    JOIN a.itens ai
    JOIN ai.servico s
    JOIN ai.profissional prof
    JOIN a.statusAgendamento sa
    WHERE a.cliente.id = :clienteId
      AND ai.canceladoEm IS NULL
      AND (:usuarioId IS NULL OR prof.usuario.id = :usuarioId)
""")
    List<TotalGastoItem> buscarItensTotalGasto(
            @Param("clienteId") Long clienteId,
            @Param("usuarioId") Long usuarioId
    );

    @Query("""
    SELECT COUNT(DISTINCT a.id)
    FROM Agendamento a
    JOIN a.statusAgendamento sa
    WHERE a.profissional.id = :profissionalId
      AND sa.estado = 'concluido'
""")
    Long countAgendamentosConcluidosPorProfissional(@Param("profissionalId") Long profissionalId);

    @Query("""
    SELECT COUNT(DISTINCT a.cliente.id)
    FROM Agendamento a
    JOIN a.itens ai
    JOIN ai.profissional p
    JOIN a.statusAgendamento sa
    JOIN a.cliente c
    JOIN c.usuario cu
    WHERE p.usuario.id = :usuarioId
      AND sa.estado = 'concluido'
      AND cu.ativo = true
""")
    Long countClientesAtendidosAtivosPorUsuarioProfissional(@Param("usuarioId") Long usuarioId);

    @Query("""
    SELECT DISTINCT cs.categoria
    FROM ServicoProfissional sp
    JOIN sp.servico s
    JOIN s.categoriaServico cs
    WHERE sp.profissional.id = :profissionalId
""")
    List<String> findCategoriasByProfissionalId(@Param("profissionalId") Long profissionalId);

    @Query("""
        SELECT a
        FROM Agendamento a
        WHERE a.statusAgendamento.estado = 'aguardando sinal'
          AND a.criadoEm < :limite
    """)
    List<Agendamento> findReservasSinalExpiradas(@Param("limite") LocalDateTime limite);
}