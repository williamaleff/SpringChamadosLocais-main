package br.com.springboot.treinamento_dev.controllers;

import org.springframework.web.bind.annotation.*;

import br.com.springboot.treinamento_dev.model.device.Device;

import java.io.IOException;
import java.net.InetAddress;
import java.util.List;
import java.util.concurrent.*;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*") // ⚠️ Libera para qualquer origem, use com cautela
public class PingController {

    private final ExecutorService executor = Executors.newFixedThreadPool(10);

    @PostMapping("/ping-devices2")
    public List<Device> pingDevices(@RequestBody List<Device> devices) {

        devices.forEach(device -> {
            Future<Boolean> future = executor.submit(() -> isReachable(device.getIp(), 2000));
            try {
                device.setOnline(future.get(2500, TimeUnit.MILLISECONDS));
            } catch (Exception e) {
                device.setOnline(false);
            }
        });

        return devices;
    }

    private boolean isReachable(String ip, int timeoutMs) {
        try {
            InetAddress address = InetAddress.getByName(ip);
            return address.isReachable(timeoutMs);
        } catch (IOException e) {
            return false;
        }
    }
}
