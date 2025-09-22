package br.com.springboot.treinamento_dev.controllers;

import com.nitgen.SDK.BSP.NBioBSPJNI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;

import java.util.Map;

import javax.xml.bind.DatatypeConverter;

@RestController
@CrossOrigin(origins = "http://localhost:5173")
@RequestMapping("/api/public/v1/captura")
public class BiometricCaptureController {

    @GetMapping("/Capturar/{id}")
    public ResponseEntity<?> capturarDigital(@PathVariable("id") Long id) {
        NBioBSPJNI bsp = new NBioBSPJNI();

        // Verifica se o SDK foi inicializado corretamente
        if (bsp.IsErrorOccured()) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Erro ao iniciar o SDK: " + bsp.GetErrorCode());
        }

        try {
            // Abrindo o dispositivo biométrico
            bsp.OpenDevice();
            if (bsp.IsErrorOccured()) {
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                        .body("Erro ao abrir dispositivo: " + bsp.GetErrorCode());
            }

            // Criando handle para captura da digital
            NBioBSPJNI.FIR_HANDLE hCapturedFIR = bsp.new FIR_HANDLE();
            Boolean bFingerExist = false; // Usando um wrapper Boolean

            bsp.CheckFinger(bFingerExist); // Passando o Boolean como argumento
            // bsp.SetDeviceCtrl(NBioBSPJNI.DEVICE_CTRL.LED, true);
            int maxAttempts = 60; // Tempo limite (30 segundos)
            int attempts = 0;

            // Aguarda até que o dedo seja detectado
            while (attempts < maxAttempts) {
                bsp.CheckFinger(bFingerExist); // Correção: Passando objeto correto

                if (bsp.IsErrorOccured()) {
                    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                            .body("Erro ao verificar dedo: " + bsp.GetErrorCode());
                }

                // if (bFingerExist.Value) { // Correção: Acessando corretamente o valor
                // break;
                // }

                if (bFingerExist) { // Se for verdadeiro, dedo foi detectado
                    System.out.println("Dedo detectado!");

                    break;
                }

                Thread.sleep(500); // Aguarda 500ms antes de tentar novamente
                attempts++;
            }

            if (attempts >= maxAttempts) {
                return ResponseEntity.status(HttpStatus.REQUEST_TIMEOUT)
                        .body("Tempo limite atingido: Nenhuma digital detectada.");
            }

            // Captura a digital
            bsp.Capture(hCapturedFIR);
            if (bsp.IsErrorOccured()) {
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                        .body("Erro ao capturar digital: " + bsp.GetErrorCode());
            }

            // Converte a digital capturada para um template textual
            NBioBSPJNI.FIR_TEXTENCODE textFIR = bsp.new FIR_TEXTENCODE();
            bsp.GetTextFIRFromHandle(hCapturedFIR, textFIR);

            // Gera hash SHA-256 da digital
            //String hash = calculateSHA256(textFIR.TextFIR);

            // Fecha o dispositivo corretamente
            bsp.CloseDevice();
            bsp.dispose();

            // Retorna o hash da digital capturada
            // return ResponseEntity.ok("{\"fingerprint\": \"" + hash + "\"}");
            //Map<String, String> response = new HashMap<>();
            //response.put("fingerprint", textFIR.TextFIR);
            //return ResponseEntity.ok(textFIR.TextFIR);
            return ResponseEntity.ok("\"" + textFIR.TextFIR + "\"");

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Erro ao capturar digital: " + e.getMessage());
        } finally {
            bsp.dispose();
        }
    }

    private String calculateSHA256(String data) throws NoSuchAlgorithmException {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] hashBytes = digest.digest(data.getBytes(StandardCharsets.UTF_8));
        return DatatypeConverter.printHexBinary(hashBytes).toLowerCase();
    }
}
