package br.com.springboot.treinamento_dev.controllers;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

import br.com.springboot.treinamento_dev.service.EmailService;

@RestController
@RequestMapping("/api/email")
public class EmailController {

        @Autowired
        private EmailService emailService;

        @PostMapping(value = "enviar") //mapeia a url
	    @ResponseBody //descrição da resposta
	    public ResponseEntity<String> enviar(@RequestParam(required = false, defaultValue = "alefewilliam@gmail.com", name="email") String email,
	        @RequestParam(required = false, defaultValue = "Novo Usuário cadastrado", name="titulo") String titulo,
	        @RequestParam(required = false, defaultValue = "Você está recebendo um email de teste", name="mensagem") String mensagem) { //Reebe os dados para salvar
	    try {

	    	emailService.enviarEmailTexto(email,titulo,mensagem);

	    	return new ResponseEntity<String>("Enviado", HttpStatus.OK);
	    } catch (Exception e) {
		      return new ResponseEntity<>(null, HttpStatus.INTERNAL_SERVER_ERROR);
		}
	    
	    }
	    
}
