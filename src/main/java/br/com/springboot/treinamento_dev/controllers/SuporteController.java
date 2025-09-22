package br.com.springboot.treinamento_dev.controllers;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.google.common.net.HttpHeaders;
import org.springframework.http.MediaType;

import br.com.springboot.treinamento_dev.model.Suporte;
import br.com.springboot.treinamento_dev.repository.SuporteRepository;
import br.com.springboot.treinamento_dev.service.SuporteService;

@RestController
@RequestMapping("/api/suporte")
public class SuporteController {

    @Autowired
    private SuporteService suporteService;

    @Autowired
    private SuporteRepository suporteRepository;

    @PostMapping("/upload")
    public ResponseEntity<String> uploadArquivo(@RequestParam("file") MultipartFile file) {
        try {
            suporteService.processarArquivo(file);
            return ResponseEntity.ok("Arquivo processado com sucesso!");
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Erro ao processar o arquivo.");
        }
    }

    @GetMapping("/exportar")
public ResponseEntity<byte[]> exportarChamadosComoTxt() throws IOException {
    List<Suporte> chamados = suporteRepository.findAll();

    // Agrupar por data do chamado
    Map<String, List<Suporte>> chamadosPorData = chamados.stream()
            .collect(Collectors.groupingBy(Suporte::getDataDoChamado));

    StringBuilder conteudo = new StringBuilder();

    // Gerar conteúdo no formato original
    chamadosPorData.entrySet().stream()
        .sorted(Map.Entry.comparingByKey())
        .forEach(entry -> {
            String data = entry.getKey();
            List<Suporte> lista = entry.getValue();

            conteudo.append(formatarDataParaTxt(data)).append(";\n");
            for (Suporte suporte : lista) {
                conteudo.append(suporte.getTipoDeChamado()).append(";")
                        .append(suporte.getDescricaoDoChamado()).append("; ")
                        .append(suporte.getRequerente()).append(";\n");
            }
            conteudo.append(";\n"); // linha separadora
        });

    // Gerar o arquivo .txt em memória
    byte[] arquivo = conteudo.toString().getBytes("UTF-8");

    return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=chamados_exportados.txt")
            .contentType(MediaType.TEXT_PLAIN)
            .body(arquivo);
}
private String formatarDataParaTxt(String dataIso) {
    LocalDate localDate = LocalDate.parse(dataIso);
    return localDate.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
}


}
