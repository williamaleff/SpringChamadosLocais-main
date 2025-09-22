package br.com.springboot.treinamento_dev.service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import br.com.springboot.treinamento_dev.model.Suporte;
import br.com.springboot.treinamento_dev.repository.SuporteRepository;

@Service
public class SuporteService {

    @Autowired
    private SuporteRepository suporteRepository;

    private final Random random = new Random();

    public void processarArquivo(MultipartFile file) throws IOException {
        List<Suporte> suportes = new ArrayList<>();
        String currentDate = null;

        List<String> linhas = new BufferedReader(new InputStreamReader(file.getInputStream(), "UTF-8"))
                .lines()
                .collect(Collectors.toList());

        for (String linha : linhas) {
            linha = linha.trim();
            if (linha.isEmpty()) continue;

            // Verifica se é uma data
            if (linha.matches("\\d{2}/\\d{2}/\\d{4};")) {
                currentDate = linha.replace(";", "");
            } else {
                String[] partes = linha.split(";");
                if (partes.length >= 3 && currentDate != null) {
                    Suporte suporte = new Suporte();
                    suporte.setDataDoChamado(formatarData(currentDate));
                    suporte.setTipoDeChamado(removerAcentos(partes[0].trim()));
                    suporte.setDescricaoDoChamado(removerAcentos(partes[1].trim()));
                    suporte.setRequerente(removerAcentos(partes[2].trim()));
                    suporte.setHorarioDeAberturaDoChamado(gerarHorarioAleatorio());
                    suporte.setChamadoGlpi(null); // ou algum valor padrão
                    suportes.add(suporte);
                }
            }
        }

        suporteRepository.saveAll(suportes);
    }

    private String gerarHorarioAleatorio() {
        int hora = 9 + random.nextInt(9); // entre 9 e 17
        int minuto = random.nextInt(60);
        int segundo = random.nextInt(60);
        return String.format("%02d:%02d:%02d", hora, minuto, segundo);
    }

    private String formatarData(String data) {
        LocalDate localDate = LocalDate.parse(data, DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        return localDate.toString(); // Formato ISO yyyy-MM-dd
    }

    private String removerAcentos(String texto) {
        if (texto == null) return null;
        String normalizado = Normalizer.normalize(texto, Normalizer.Form.NFD);
        return normalizado.replaceAll("[\\p{InCombiningDiacriticalMarks}]", "")
                          .replace("ç", "c")
                          .replace("Ç", "C");
    }
}
