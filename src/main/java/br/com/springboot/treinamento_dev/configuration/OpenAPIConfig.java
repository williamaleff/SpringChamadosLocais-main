package br.com.springboot.treinamento_dev.configuration;

import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;

@OpenAPIDefinition(
    info = @Info(
        title = "Minha API",
        version = "1.0",
        description = "Descrição da API"
    )
)
@Configuration
public class OpenAPIConfig {
    // Configurações adicionais, se necessário
}
