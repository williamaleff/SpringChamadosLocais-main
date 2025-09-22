package br.com.springboot.treinamento_dev.model;

public class DTOChamadoPDF {
    private String data;
    private String requerente;
    private String tipo;
    private String descricao;    

    public String getData() {
        return data;
    }
    public void setData(String data) {
        this.data = data;
    }
    public String getRequerente() {
        return requerente;
    }
    public void setRequerente(String requerente) {
        this.requerente = requerente;
    }
    public String getTipo() {
        return tipo;
    }
    public void setTipo(String tipo) {
        this.tipo = tipo;
    }
    public String getDescricao() {
        return descricao;
    }
    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }
}
