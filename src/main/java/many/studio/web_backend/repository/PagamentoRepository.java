package many.studio.web_backend.repository;

import many.studio.web_backend.entity.Pagamento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface PagamentoRepository extends JpaRepository<Pagamento, Long> {

    @Query("""
    SELECT DISTINCT pg
    FROM Pagamento pg
    JOIN pg.agendamento a
    JOIN a.itens ai
    WHERE a.cliente.id = :clienteId
      AND pg.statusPagamento.estado = :estado
      AND (:usuarioId IS NULL OR ai.profissional.usuario.id = :usuarioId)
""")
    List<Pagamento> findByAgendamentoClienteIdAndStatusPagamentoEstado(
            @Param("clienteId") Long clienteId,
            @Param("estado") String estado,
            @Param("usuarioId") Long usuarioId
    );

    Optional<Pagamento> findByAgendamentoId(Long agendamentoId);

    @Query("""
    SELECT CASE WHEN COUNT(pg) > 0 THEN true ELSE false END
    FROM Pagamento pg
    WHERE pg.agendamento.id = :agendamentoId
      AND pg.tipoPagamento.tipo = 'sinal'
      AND pg.statusPagamento.estado = 'pago'
""")
    boolean existsSinalPago(@Param("agendamentoId") Long agendamentoId);

    @Query("""
    SELECT pg.valor
    FROM Pagamento pg
    WHERE pg.agendamento.id = :agendamentoId
      AND pg.tipoPagamento.tipo = 'sinal'
      AND pg.statusPagamento.estado = 'pago'
    ORDER BY pg.pagoEm DESC
    """)
    List<Double> findValoresSinalPagos(@Param("agendamentoId") Long agendamentoId);
}
