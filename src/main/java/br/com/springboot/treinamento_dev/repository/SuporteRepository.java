package br.com.springboot.treinamento_dev.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import br.com.springboot.treinamento_dev.model.Suporte;

public interface SuporteRepository extends JpaRepository<Suporte, Long> {
     List<Suporte> findByDataDoChamadoContaining(String mesEAno);
}
