package br.com.springboot.treinamento_dev.repository.device;

import br.com.springboot.treinamento_dev.model.device.Device;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeviceRepository extends JpaRepository<Device, String> {
}
