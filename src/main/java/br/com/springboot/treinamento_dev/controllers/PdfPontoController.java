package br.com.springboot.treinamento_dev.controllers;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.time.Month;
import java.time.format.TextStyle;

import org.springframework.http.ResponseEntity;

import com.itextpdf.text.BadElementException;
import com.itextpdf.text.BaseColor;
import com.itextpdf.text.Chunk;
import com.itextpdf.text.FontFactory;
import com.itextpdf.text.PageSize;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.pdf.BaseFont;
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;

import br.com.springboot.treinamento_dev.model.RegistroPonto;
import br.com.springboot.treinamento_dev.model.RelatorioPontoDTO;

import java.util.stream.Stream;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import com.itextpdf.text.DocumentException;
import com.itextpdf.text.Element;
import com.itextpdf.text.Font;
import com.itextpdf.text.Image;
import com.itextpdf.text.Phrase;
import com.itextpdf.text.Document;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.time.Duration;
import java.time.LocalTime;

import java.util.*;

@RestController
@CrossOrigin(origins = "http://localhost:5173")
public class PdfPontoController {
    @GetMapping("/ponto/registros/funcionario/pdf")
    public ResponseEntity<byte[]> gerarPdfRegistroFuncionario(
            @RequestParam Long funcionarioId,
            @RequestParam int ano,
            @RequestParam int mes,
            @RequestBody RelatorioPontoDTO dto) {

        Font boldFont12 = FontFactory.getFont("Calibri", BaseFont.CP1252, BaseFont.EMBEDDED, 12, Font.BOLD, BaseColor.BLACK);
        Font normalFont12 = FontFactory.getFont("Calibri", BaseFont.CP1252, BaseFont.EMBEDDED, 12, Font.NORMAL, BaseColor.BLACK);

        dto.setAno(ano);
        dto.setMes(mes);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4, 20, 15, 30, 0);

        List<RegistroPonto> registrosOrdenados = dto.getRegistrosPontos();

        if (registrosOrdenados == null || registrosOrdenados.isEmpty()) {
            try {
                byte[] pdfBytes;
                pdfBytes = gerarPdfSemRegistros(funcionarioId, dto.getAno(), dto.getMes());
                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_PDF);
                headers.setContentDispositionFormData("filename", "registro_ponto_" + funcionarioId + ".pdf");

                return ResponseEntity.ok()
                        .headers(headers)
                        .body(pdfBytes);
            } catch (DocumentException | IOException e) {
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                        .body(("Erro ao gerar PDF: " + e.getMessage()).getBytes());
            }

        }

        // Ordena os registros manualmente no Java 7
        Collections.sort(registrosOrdenados, new Comparator<RegistroPonto>() {
            @Override
            public int compare(RegistroPonto r1, RegistroPonto r2) {
                // Primeiro compara por Localização (ordem alfabética)
                int result = r1.getLocalizacao().compareTo(r2.getLocalizacao());

                // Se a localização for a mesma, ordena pelo Nome (ordem alfabética)
                if (result == 0) {
                    result = r1.getNome().compareTo(r2.getNome());
                }

                return result;
            }
        });

        try {
            PdfWriter.getInstance(document, baos);
            document.open();

            // --- Cabeçalho com logo e dados institucionais ---
            PdfPTable headerTable = new PdfPTable(2);
            headerTable.setWidthPercentage(80);
            headerTable.setWidths(new float[] { 1, 3 });
            headerTable.getDefaultCell().setBorder(PdfPCell.NO_BORDER);

            // Célula do logo
            PdfPCell logoCell = new PdfPCell();
            logoCell.setBorder(PdfPCell.NO_BORDER);
            try {
                InputStream is = getClass().getResourceAsStream("/imagens/" + dto.getImagem());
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
                logo.scaleToFit(120, 70);
                logo.setAlignment(Element.ALIGN_CENTER);
                logoCell.addElement(logo);
                logoCell.setPaddingLeft(60f);
                logoCell.setPaddingRight(-20f);
            } catch (IOException | BadElementException e) {
                e.printStackTrace();
            }
            headerTable.addCell(logoCell);

            // Célula do texto institucional
            Paragraph textParagraph = new Paragraph();
            textParagraph.add(new Chunk(dto.getCabecalho1(), boldFont12));
            textParagraph.add(Chunk.NEWLINE);
            textParagraph.add(new Chunk(dto.getCabecalho2(), normalFont12));
            textParagraph.add(Chunk.NEWLINE);
            textParagraph.add(new Chunk(dto.getCabecalho3(), normalFont12));
            textParagraph.add(Chunk.NEWLINE);
            textParagraph.add(new Chunk(dto.getCabecalho4(), normalFont12));
            PdfPCell textCell = new PdfPCell(textParagraph);
            textCell.setVerticalAlignment(Element.ALIGN_CENTER);
            textCell.setHorizontalAlignment(Element.ALIGN_JUSTIFIED);
            textCell.setPaddingLeft(60f);
            textCell.setBorder(PdfPCell.NO_BORDER);
            headerTable.addCell(textCell);
            document.add(headerTable);

            Duration totalHorasMes = Duration.ZERO;

            Paragraph pHeader = new Paragraph(new Chunk(dto.getTitulo(),boldFont12).setUnderline(0.5f, -2f));
            pHeader.setAlignment(Element.ALIGN_CENTER);
            document.add(pHeader);

            // Tabela com os dados do Interno (da tabela Interno) e dados do Candidatos
            PdfPTable headerTable2 = new PdfPTable(2);
            headerTable2.setWidthPercentage(100);
            headerTable2.setWidths(new float[] { 2, 2 });
            headerTable2.getDefaultCell().setBorder(PdfPCell.RECTANGLE);

            // Primeira célula: Nome, Função e Localização
            Paragraph textParagraph2 = new Paragraph();
            textParagraph2.add(Chunk.NEWLINE);
            textParagraph2.add(new Chunk("Nome: ", boldFont12));
            textParagraph2.add(new Chunk(dto.getNome(), normalFont12));
            textParagraph2.add(Chunk.NEWLINE);
            textParagraph2.add(new Chunk("Função: ", boldFont12));
            textParagraph2.add(new Chunk(dto.getFuncao() != null ? dto.getFuncao() : "", normalFont12));
            textParagraph2.add(Chunk.NEWLINE);
            textParagraph2.add(new Chunk("Localização: ", boldFont12));
            textParagraph2.add(new Chunk(
                    dto.getUltimaLocalizacao() != null ? dto.getUltimaLocalizacao() : "", normalFont12));

            PdfPCell cellHeader1 = new PdfPCell();
            cellHeader1.setBorder(PdfPCell.NO_BORDER);
            cellHeader1.addElement(textParagraph2);
            cellHeader1.setVerticalAlignment(Element.ALIGN_LEFT);
            headerTable2.addCell(cellHeader1);

            // Segunda célula: Mês/Ano, Prontuário, Mãe, Regime e Unidade
            Paragraph textParagraph3 = new Paragraph();
            textParagraph3.add(Chunk.NEWLINE);
            textParagraph3.add(new Chunk("Mês/Ano: ", boldFont12));
            textParagraph3.add(new Chunk(Month.of(dto.getMes()).getDisplayName(TextStyle.FULL, Locale.forLanguageTag("pt-BR"))
                    + " / " + dto.getAno(), normalFont12));
            textParagraph3.add(Chunk.NEWLINE);
            textParagraph3.add(new Chunk("Prontuário: ", boldFont12));
            textParagraph3.add(new Chunk(dto.getProntuario(), normalFont12));
            textParagraph3.add(Chunk.NEWLINE);
            textParagraph3.add(new Chunk("Mãe: ", boldFont12));
            textParagraph3.add(new Chunk(dto.getMae() != null ? dto.getMae() : "", normalFont12));
            textParagraph3.add(Chunk.NEWLINE);
            
            PdfPCell cellHeader2 = new PdfPCell();
            cellHeader2.setBorder(PdfPCell.NO_BORDER);
            cellHeader2.addElement(textParagraph3);
            cellHeader2.setVerticalAlignment(Element.ALIGN_LEFT);
            headerTable2.addCell(cellHeader2);

            document.add(headerTable2);

            // --- Tabela dos registros diários ---
            PdfPTable table = new PdfPTable(new float[] { 1, 1, 3, 2, 2 });
            table.setWidthPercentage(100);
            table.setSpacingBefore(10f);
            table.setSpacingAfter(10f);
            addTableHeader(table);

            for (RegistroPonto registro : registrosOrdenados) {

                table.addCell(centeredCell(String.valueOf(registro.getDayOfMonth()), registro.isWeekend()));
                table.addCell(centeredCell(
                        registro.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.forLanguageTag("pt-BR")),
                        registro.isWeekend()));

                if (registro != null) {
                    List<String> times = Arrays.asList(
                            registro.getEntrada() != null ? registro.getEntrada().toString() : "",
                            registro.getSaidaAlmoco() != null ? registro.getSaidaAlmoco().toString() : "",
                            registro.getRetornoAlmoco() != null ? registro.getRetornoAlmoco().toString() : "",
                            registro.getSaida() != null ? registro.getSaida().toString() : "");
                    table.addCell(centeredCell(String.join(" | ", times), registro.isWeekend()));
                    table.addCell(
                            centeredCell(formatDuration(calcularHorasTrabalhadas(registro)), registro.isWeekend()));
                    table.addCell(centeredCell(registro.getObservacao(), registro.isWeekend()));

                    Duration horasTrabalhadas = calcularHorasTrabalhadas(registro);
                    totalHorasMes = totalHorasMes.plus(horasTrabalhadas);
                } 
            }
            document.add(table);
            document.add(new Paragraph(new Chunk("Horas Trabalhadas no Mês: " + formatDuration(totalHorasMes), normalFont12)));

            // --- Rodapé ---
            document.add(new Paragraph("\n")); 

            Paragraph stateStamp2 = new Paragraph("________________________________________________________",
                    FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, BaseColor.BLACK));
            stateStamp2.setAlignment(Element.ALIGN_CENTER);
            document.add(stateStamp2);

            Paragraph stateStamp = new Paragraph("Responsável - " + dto.getUnidade() + " / ADMINISTRAÇÃO",
                    boldFont12);
            stateStamp.setAlignment(Element.ALIGN_CENTER);
            document.add(stateStamp);

            document.add(new Paragraph(" "));
            document.add(new Paragraph(" "));
            Paragraph pGenerated = new Paragraph("Gerado em: " +
                    new SimpleDateFormat("dd/MM/yyyy 'às' HH:mm:ss").format(new Date()),
                    normalFont12);
            pGenerated.setAlignment(Element.ALIGN_RIGHT);
            document.add(pGenerated);

            document.close();
        } catch (DocumentException e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }

        byte[] pdfBytes = baos.toByteArray();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition.builder("attachment")
                .filename("registro_funcionario_mes.pdf").build());
        return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
    }

    private byte[] gerarPdfSemRegistros(Long funcionarioId, int ano, int mes) throws DocumentException, IOException {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        Document document = new Document();
        PdfWriter.getInstance(document, outputStream);

        document.open();

        Font boldFont12 = FontFactory.getFont("Calibri", BaseFont.CP1252, BaseFont.EMBEDDED, 12, Font.BOLD, BaseColor.BLACK);
        Font normalFont12 = FontFactory.getFont("Calibri", BaseFont.CP1252, BaseFont.EMBEDDED, 12, Font.NORMAL, BaseColor.BLACK);

        document.add(new Paragraph("Relatório de Frequência", boldFont12));
        document.add(new Paragraph("\n"));
        document.add(new Paragraph("Funcionário ID: " + funcionarioId, normalFont12));
        document.add(new Paragraph("Período: " + mes + "/" + ano, normalFont12));
        document.add(new Paragraph("\n"));

        Font warningFont = new Font(Font.FontFamily.HELVETICA, 14, Font.BOLD, BaseColor.RED);
        document.add(new Paragraph("⚠️ Nenhum registro de ponto encontrado para este período.", warningFont));

        document.close();

        return outputStream.toByteArray();
    }

    private void addTableHeader(PdfPTable table) {
        Font boldFont12 = FontFactory.getFont("Calibri", BaseFont.CP1252, BaseFont.EMBEDDED, 12, Font.BOLD, BaseColor.WHITE);
        
        BaseColor headerColor = BaseColor.DARK_GRAY;
        Stream.of("Dia", "Dia da Semana", "Registros dos Pontos", "Horas Trabalhadas", "Observação")
                .forEach(columnTitle -> {
                    PdfPCell header = new PdfPCell();
                    header.setBackgroundColor(headerColor);
                    header.setBorderWidth(1);
                    header.setPhrase(new Phrase(columnTitle, boldFont12));
                    header.setHorizontalAlignment(Element.ALIGN_CENTER);
                    header.setVerticalAlignment(Element.ALIGN_CENTER);
                    table.addCell(header);
                });
    }

    private PdfPCell centeredCell(String text, boolean isWeekend) {
        Font normalFont12 = FontFactory.getFont("Calibri", BaseFont.CP1252, BaseFont.EMBEDDED, 12, Font.NORMAL, BaseColor.BLACK);

        PdfPCell cell = new PdfPCell(new Phrase(text, normalFont12));
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        if (isWeekend) {
            cell.setBackgroundColor(BaseColor.GREEN);
        }
        return cell;
    }

    private String formatDuration(Duration duration) {
        long hours = duration.toHours();
        long minutes = duration.minusHours(hours).toMinutes();
        long seconds = duration.minusHours(hours).minusMinutes(minutes).getSeconds();
        return String.format("%02d:%02d:%02d", hours, minutes, seconds);
    }

    private Duration calcularHorasTrabalhadas(RegistroPonto registro) {
        List<LocalTime> pontos = new ArrayList<>();

        if (registro.getEntrada() != null) {
            pontos.add(registro.getEntrada());
        }
        if (registro.getSaidaAlmoco() != null) {
            pontos.add(registro.getSaidaAlmoco());
        }
        if (registro.getRetornoAlmoco() != null) {
            pontos.add(registro.getRetornoAlmoco());
        }
        if (registro.getSaida() != null) {
            pontos.add(registro.getSaida());
        }

        // Se há pelo menos 2 registros, o cálculo é válido
        if (pontos.size() >= 2) {
            if (pontos.size() == 2 || pontos.size() == 3) {
                // Para 2 ou 3 batidas, consideramos somente o intervalo entre o primeiro e o
                // segundo ponto
                return Duration.between(pontos.get(0), pontos.get(1));
            } else if (pontos.size() == 4) {
                Duration periodoManha = Duration.between(pontos.get(0), pontos.get(1));
                Duration periodoTarde = Duration.between(pontos.get(2), pontos.get(3));
                return periodoManha.plus(periodoTarde);
            }
        }

        return Duration.ZERO;
    }

}
