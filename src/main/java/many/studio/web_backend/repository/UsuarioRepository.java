package many.studio.web_backend.repository;

import many.studio.web_backend.entity.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByEmail(String email);
    boolean existsByEmail(String email);
    boolean existsById(Long id);
    long countByPerfilPerfilAndAtivoTrue(String perfil);

}
