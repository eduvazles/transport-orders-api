package com.transport.api.service;

import com.transport.api.dto.CreateDriverRequest;
import com.transport.api.dto.DriverResponse;
import com.transport.api.entity.Driver;
import com.transport.api.mapper.DriverMapper;
import com.transport.api.repository.DriverRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DriverService {

    private static final Logger log = LoggerFactory.getLogger(DriverService.class);

    private final DriverRepository driverRepository;
    private final DriverMapper driverMapper;

    public DriverService(DriverRepository driverRepository, DriverMapper driverMapper) {
        this.driverRepository = driverRepository;
        this.driverMapper = driverMapper;
    }

    @Transactional
    public DriverResponse createDriver(CreateDriverRequest request) {
        Driver saved = driverRepository.save(driverMapper.toEntity(request));
        log.info("Nuevo conductor: {}", saved.getId());
        return driverMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<DriverResponse> getActiveDrivers() {
        return driverRepository.findByActiveTrue().stream()
                .map(driverMapper::toResponse)
                .toList();
    }
}
