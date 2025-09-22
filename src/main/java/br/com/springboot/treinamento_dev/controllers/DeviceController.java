package br.com.springboot.treinamento_dev.controllers;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import br.com.springboot.treinamento_dev.model.device.Device;
import br.com.springboot.treinamento_dev.model.device.DeviceDTO;
import br.com.springboot.treinamento_dev.repository.device.DeviceRepository;

import java.util.List;
import java.util.concurrent.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*") // Libera o CORS para seu frontend
public class DeviceController {

    @Autowired
    private DeviceRepository deviceRepository;

    private final ExecutorService executorService = Executors.newFixedThreadPool(10);

    @GetMapping("/ping-devices-from-db")
    public List<DeviceDTO> pingDevicesFromDatabase() {
        List<Device> devices = deviceRepository.findAll();

        // Converter Device para DeviceDTO
        List<DeviceDTO> deviceDTOs = devices.stream().map(device -> {
            DeviceDTO dto = new DeviceDTO();
            dto.setId(device.getId());
            dto.setName(device.getName());
            dto.setIp(device.getIp());
            dto.setType(device.getType());
            dto.setOnline(device.isOnline());
            return dto;
        }).collect(Collectors.toList());

        // Reutiliza o método original
        return pingDevices(deviceDTOs);
    }

    @PostMapping("/ping-devices")
    public List<DeviceDTO> pingDevices(@RequestBody List<DeviceDTO> devices) {
        List<Future<DeviceDTO>> futures = devices.stream().map(device -> executorService.submit(() -> {
            boolean reachable = isReachable(device.getIp(), 2000);
            device.setOnline(reachable);
            return device;
        })).collect(Collectors.toList());

        return futures.stream().map(future -> {
            try {
                return future.get();
            } catch (Exception e) {
                DeviceDTO fallback = new DeviceDTO();
                fallback.setId("error");
                fallback.setName("Erro ao verificar");
                fallback.setIp("0.0.0.0");
                fallback.setType("unknown");
                fallback.setOnline(false);
                return fallback;
            }
        }).collect(Collectors.toList());
    }

    @PostMapping("/add-device")
    public Device addDevice(@RequestBody Device device) {
        device.setOnline(false); // status inicial como offline
        return deviceRepository.save(device);
    }

    @DeleteMapping("/devices/{id}")
    public ResponseEntity<Void> deleteDevice(@PathVariable String id) {
        if (deviceRepository.existsById(id)) {
            deviceRepository.deleteById(id);
            return ResponseEntity.noContent().build();
        } else {
            return ResponseEntity.notFound().build();
        }
    }

    @PutMapping("/devices/{id}")
    public ResponseEntity<Device> updateDevice(@PathVariable String id, @RequestBody Device updatedDevice) {
        return deviceRepository.findById(id)
                .map(device -> {
                    device.setName(updatedDevice.getName());
                    device.setIp(updatedDevice.getIp());
                    device.setType(updatedDevice.getType());
                    device.setOnline(updatedDevice.isOnline()); // ou false, se quiser resetar
                    return ResponseEntity.ok(deviceRepository.save(device));
                }).orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/add-multiple-devices")
    public List<Device> addMultipleDevices(@RequestBody List<Device> devices) {
        // Garante que todos os dispositivos comecem como offline
        devices.forEach(device -> device.setOnline(false));
        return deviceRepository.saveAll(devices);
    }

    private boolean isReachable(String ip, int timeoutMillis) {
        try {
            String os = System.getProperty("os.name").toLowerCase();
            ProcessBuilder processBuilder;

            if (os.contains("win")) {
                // Windows: -n 1 (1 ping), -w timeout (ms)
                processBuilder = new ProcessBuilder("ping", "-n", "1", "-w", String.valueOf(timeoutMillis), ip);
            } else {
                // Unix/Linux/Mac: -c 1 (1 ping), -W timeout (s)
                int timeoutSec = timeoutMillis / 1000;
                if (timeoutSec <= 0)
                    timeoutSec = 1; // mínimo 1 segundo
                processBuilder = new ProcessBuilder("ping", "-c", "1", "-W", String.valueOf(timeoutSec), ip);
            }

            Process process = processBuilder.start();
            int returnCode = process.waitFor();

            return returnCode == 0;
        } catch (Exception e) {
            return false;
        }
    }

}
