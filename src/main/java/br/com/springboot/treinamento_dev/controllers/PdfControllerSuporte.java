package br.com.springboot.treinamento_dev.controllers;

import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.Map.Entry;

import com.itextpdf.text.Element;
import com.itextpdf.text.Font;
import com.itextpdf.text.FontFactory;
import com.itextpdf.text.Image;
import com.itextpdf.text.PageSize;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.Phrase;
import com.itextpdf.text.pdf.BaseFont;
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;

import br.com.springboot.treinamento_dev.model.ChamadosDTO;
import br.com.springboot.treinamento_dev.model.DTOChamadoPDF;
import br.com.springboot.treinamento_dev.model.Suporte;
import br.com.springboot.treinamento_dev.repository.DataRepository;
import br.com.springboot.treinamento_dev.repository.PeriodoRepository;
import br.com.springboot.treinamento_dev.repository.SuporteRepository;
import br.com.springboot.treinamento_dev.repository.UserRepository;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;

import com.itextpdf.text.BadElementException;
import com.itextpdf.text.BaseColor;
import com.itextpdf.text.Chunk;
import com.itextpdf.text.Document;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import java.io.ByteArrayOutputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;

@RestController
@RequestMapping("/api/pdf")
public class PdfControllerSuporte {

    @Autowired
    private PeriodoRepository periodoRepository;

    @Autowired
    private DataRepository dataRepository;

    @Autowired
    private SuporteRepository dataRepository2;

    @Autowired /* IC /CD ou CDI - injeção de dependência */
    private UserRepository userRepository;

    // @PostMapping("/chamado")
    @GetMapping("/chamado")
    public ResponseEntity<byte[]> gerarPdf(/* @RequestBody ChamadosDTO dto */) {

        // buscar no mes de maio
         List<Suporte> chamados = periodoRepository.buscarPorPeriodo("2025-08-01",
         "2025-08-31");
        // List<Suporte> chamados = periodoRepository.buscarPorPeriodo("2024-01-01",
        // "2025-06-07");
        //List<Suporte> chamados = userRepository.findAll();

        ChamadosDTO dto = new ChamadosDTO();
        dto.setImagem("image.png");
        dto.setCabecalho1("UNIDADE PRISIONAL REGIONAL DE SOBRAL");
        dto.setCabecalho2("Chamados cotic upsobral - William Alefe");
        dto.setCabecalho3("Serviços efetuados no mês de ");

        Map<String, String> tipoMap = new HashMap<>();
        tipoMap.put("1", "Hardware/Software");
        tipoMap.put("2", "CFTV");
        tipoMap.put("3", "Impressora");
        tipoMap.put("4", "Telefonia");
        tipoMap.put("5", "Solicitacao de material");

        // Formatação da data
        DateTimeFormatter inputFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        DateTimeFormatter outputFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");

        List<DTOChamadoPDF> registros = chamados.stream().map(chamado -> {
            DTOChamadoPDF reg = new DTOChamadoPDF();
            // Formata a data
            LocalDate data = LocalDate.parse(chamado.getDataDoChamado(), inputFormatter);
            reg.setData(data.format(outputFormatter));
            // Ajusta o tipo com base no código
            String tipo = tipoMap.getOrDefault(chamado.getTipoDeChamado(), chamado.getTipoDeChamado());
            reg.setTipo(tipo);
            String requerente = chamado.getRequerente();
            if (requerente != null && requerente.length() > 1) {
                reg.setRequerente(requerente.substring(0, 1).toUpperCase() + requerente.substring(1));
            } else {
                reg.setRequerente(requerente != null ? requerente.toUpperCase() : null);
            }
            String descricao = chamado.getDescricaoDoChamado();
            if (descricao != null && descricao.length() > 1) {
                reg.setDescricao(descricao.substring(0, 1).toUpperCase() + descricao.substring(1));
            } else {
                reg.setDescricao(descricao != null ? descricao.toUpperCase() : null);
            }

            return reg;
        }).collect(Collectors.toList());

        dto.setRegistros(registros);

        FontFactory.register("src/main/resources/fonts/Calibri-regular.ttf", "Calibri");
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        // Modo retrato
        Document document = new Document(PageSize.A4, 36, 36, 54, 36);
        // NO final é a
        // numeracao da borda
        // Modo Paisagem
        // Document document = new Document(PageSize.A4.rotate(), 36, 36, 5, 5);

        // Obtém a lista original de registros
        List<DTOChamadoPDF> registrosOrdenados = dto.getRegistros();

        // Ordena os registros manualmente no Java 7
        Collections.sort(registrosOrdenados, new Comparator<DTOChamadoPDF>() {
            @Override
            public int compare(DTOChamadoPDF r1, DTOChamadoPDF r2) {
                // Primeiro compara por Localização (ordem alfabética)
                // int result = r1.getData().compareTo(r2.getData());
                // int result = r1.getData().substring(0, 7).compareTo(r2.getData().substring(0,
                // 7));

                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");

                LocalDate date1 = LocalDate.parse(r1.getData(), formatter);
                LocalDate date2 = LocalDate.parse(r2.getData(), formatter);

                int result = date1.getYear() == date2.getYear()
                        ? Integer.compare(date1.getMonthValue(), date2.getMonthValue())
                        : Integer.compare(date1.getYear(), date2.getYear());

                // Se a localização for a mesma, ordena pelo Requerente (ordem alfabética)
                if (result == 0) {
                    result = r1.getData().compareTo(r2.getData());
                }

                return result;
            }
        });

        String dataAtual = "";
        boolean primeiraPagina = true;
        PdfPTable table = null; // Declaração fora do laço para manter o escopo
        int count = 1;

        try {
            PdfWriter.getInstance(document, baos);
            document.open();

            for (DTOChamadoPDF registro : registrosOrdenados) {

                // Se a localização mudou, cria uma nova página
                if (!registro.getData().substring(3, 10).equals(dataAtual)) {

                    if (!primeiraPagina) {
                        document.add(table);
                        document.newPage(); // Adiciona uma nova página
                        count = 1;
                    }
                    primeiraPagina = false;
                    dataAtual = registro.getData().substring(3, 10);

                    // Adiciona o título da nova seção com o nome da localização
                    Font tituloFont = FontFactory.getFont("Calibri", BaseFont.CP1252, BaseFont.EMBEDDED, 15, Font.BOLD,
                            BaseColor.BLACK);
                    Paragraph titulo = new Paragraph(formatarMesEAno(dataAtual), tituloFont);
                    titulo.setSpacingBefore(10f);
                    titulo.setSpacingAfter(10f);
                    document.add(titulo);
                    document.add(new Paragraph("\n"));

                    // Cabeçalho com logo e texto institucional
                    PdfPTable headerTable = new PdfPTable(2);
                    headerTable.setWidthPercentage(100);
                    headerTable.setWidths(new float[] { 2, 5 });
                    headerTable.getDefaultCell().setBorder(PdfPCell.NO_BORDER);

                    // Logo
                    PdfPCell logoCell = new PdfPCell();
                    logoCell.setBorder(PdfPCell.NO_BORDER);
                    logoCell.setPaddingLeft(5f);
                    logoCell.setPaddingRight(-15f);
                    try (InputStream is = getClass().getResourceAsStream("/imagens/" + dto.getImagem())) {
                        if (is == null) {
                            throw new FileNotFoundException("Imagem não encontrada no classpath!");
                        }
                        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
                        byte[] data = new byte[16384];
                        int nRead;
                        while ((nRead = is.read(data, 0, data.length)) != -1) {
                            buffer.write(data, 0, nRead);
                        }
                        buffer.flush();
                        byte[] imageBytes = buffer.toByteArray();
                        Image logo = Image.getInstance(imageBytes);
                        logo.scaleToFit(180, 90);
                        // logo.scaleToFit(200, 100); // Aumenta a escala da imagem
                        // logo.scaleAbsolute(200, 100); // Define um tamanho fixo para a imagem
                        logo.setAlignment(Element.ALIGN_CENTER);

                        logoCell.addElement(logo);
                        logoCell.setHorizontalAlignment(Element.ALIGN_CENTER);
                        logoCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
                        logoCell.setBorder(PdfPCell.NO_BORDER);
                        logoCell.setFixedHeight(100f); // Ajuste conforme necessário
                    } catch (IOException | BadElementException e) {
                        e.printStackTrace();
                    }
                    headerTable.addCell(logoCell);

                    // Texto institucional
                    Font boldFont = FontFactory.getFont("Calibri", BaseFont.CP1252, BaseFont.EMBEDDED, 20, Font.BOLD,
                            BaseColor.BLACK);
                    Font normalFont = FontFactory.getFont("Calibri", BaseFont.CP1252, BaseFont.EMBEDDED, 20,
                            Font.NORMAL,
                            BaseColor.BLACK);
                    Paragraph textParagraph = new Paragraph();
                    textParagraph.add(new Chunk(dto.getCabecalho1(), boldFont).setUnderline(0.5f, -2f));
                    textParagraph.add(Chunk.NEWLINE);
                    textParagraph.add(new Chunk(dto.getCabecalho2(), normalFont));
                    textParagraph.add(Chunk.NEWLINE);
                    textParagraph.add(new Chunk(dto.getCabecalho3() + formatarMesEAno(dataAtual), normalFont));
                    PdfPCell textCell = new PdfPCell(textParagraph);
                    textCell.setVerticalAlignment(Element.ALIGN_CENTER);
                    textCell.setHorizontalAlignment(Element.ALIGN_CENTER);
                    textCell.setBorder(PdfPCell.NO_BORDER);
                    // Reduz o padding à esquerda para aproximar do logo
                    textCell.setPaddingRight(5f);
                    textCell.setPaddingLeft(-25f);
                    headerTable.addCell(textCell);

                    document.add(headerTable);

                    float[] tableColWidths = { 1, 2, 2, 3, 7 };
                    table = new PdfPTable(tableColWidths);
                    table.setWidthPercentage(100);
                    table.setSpacingBefore(10f);
                    table.setSpacingAfter(10f);

                    addTableHeader(table);

                }

                // Preenchendo as linhas da tabela
                table.addCell(centeredCell(String.valueOf(count)));
                table.addCell(centeredCell(registro.getData()));
                table.addCell(centeredCell(registro.getRequerente()));
                table.addCell(centeredCell(registro.getTipo()));
                // Campo "Assinatura" em branco
                table.addCell(centeredCell(registro.getDescricao()));
                count++;
            }

            // Adiciona a última tabela criada ao documento
            if (table != null) {
                document.add(table);
            }

            document.close();
        } catch (Exception e) {
            e.printStackTrace();
        }

        byte[] pdfBytes = baos.toByteArray();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition.builder("attachment")
                .filename("registros_mes.pdf")
                .build());
        return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
    }

    private void addTableHeader(PdfPTable table) {
        Font headerFont = FontFactory.getFont("Calibri", BaseFont.CP1252, BaseFont.EMBEDDED, 12, Font.BOLD,
                BaseColor.BLACK);
        BaseColor headerColor = BaseColor.LIGHT_GRAY;

        Stream.of("", "Data", "Requerente", "Tipo", "Descricao")
                .forEach(columnTitle -> {
                    PdfPCell header = new PdfPCell();
                    header.setBackgroundColor(headerColor);
                    header.setBorderWidth(1);
                    header.setMinimumHeight(25f);
                    header.setPhrase(new Phrase(columnTitle, headerFont));
                    header.setHorizontalAlignment(Element.ALIGN_CENTER);
                    header.setVerticalAlignment(Element.ALIGN_CENTER);
                    table.addCell(header);
                });
    }

    private PdfPCell centeredCell(String text) {
        Font cellFont = FontFactory.getFont("Calibri", BaseFont.CP1252, BaseFont.EMBEDDED, 12, Font.NORMAL,
                BaseColor.BLACK);
        PdfPCell cell = new PdfPCell(new Phrase(text, cellFont));
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cell.setMinimumHeight(25f);
        return cell;
    }

    public static String formatarMesEAno(String mesEAno) {
        DateTimeFormatter entrada = DateTimeFormatter.ofPattern("MM/yyyy");
        YearMonth ym = YearMonth.parse(mesEAno, entrada);
        DateTimeFormatter saida = DateTimeFormatter.ofPattern("MMMM 'de' yyyy", new Locale("pt", "BR"));
        return ym.format(saida);
    }

}
