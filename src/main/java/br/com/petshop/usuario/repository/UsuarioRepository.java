package br.com.petshop.usuario.repository;

import java.util.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import br.com.petshop.usuario.model.*;

public interface UsuarioRepository extends JpaRepository<Usuario, UUID> {
    Optional<Usuario> findByEmail(String email);
    boolean existsByEmail(String email);
    long countByPerfilAndAtivoTrue(Perfil perfil);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from Usuario u where u.id = :id")
    Optional<Usuario> buscarParaAlteracao(@Param("id") UUID id);
    @Query(value = "select id from petshop.controle_usuarios where id = 1 for update", nativeQuery = true)
    Integer bloquearCadastro();
}
