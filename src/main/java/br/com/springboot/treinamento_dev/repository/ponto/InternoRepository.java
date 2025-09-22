package br.com.springboot.treinamento_dev.repository.ponto;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import br.com.springboot.treinamento_dev.model.ponto.Interno;

@Repository
public interface InternoRepository extends JpaRepository<Interno, Long> {

    @Query(value = "select u from Interno u where u.nome like %?1%")
    List<Interno> findByNameContaining(String name);

    Optional<Interno> findByProntuario(String prontuario);

    List<Interno> findByProntuarioIn(List<String> prontuarios);

}
