package br.com.springboot.treinamento_dev.model.device;

public class DeviceDTO {
    private String id;
    private String name;
    private String ip;
    private String type; // "printer", "pc", "camera"
    private boolean online;

    // Getters e setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getIp() { return ip; }
    public void setIp(String ip) { this.ip = ip; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public boolean isOnline() { return online; }
    public void setOnline(boolean online) { this.online = online; }
}
