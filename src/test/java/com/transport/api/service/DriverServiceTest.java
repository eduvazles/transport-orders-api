package com.transport.api.service;

import com.transport.api.dto.CreateDriverRequest;
import com.transport.api.dto.DriverResponse;
import com.transport.api.entity.Driver;
import com.transport.api.mapper.DriverMapper;
import com.transport.api.repository.DriverRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DriverServiceTest {

    @Mock
    private DriverRepository driverRepository;

    private DriverService driverService;

    @BeforeEach
    void setUp() {
        driverService = new DriverService(driverRepository, new DriverMapper());
    }

    @Test
    void createsDriverAndReturnsResponse() {
        CreateDriverRequest request = new CreateDriverRequest("Roberto Mendoza", "LIC-8841", true);
        Driver saved = new Driver(UUID.randomUUID(), "Roberto Mendoza", "LIC-8841", true);
        when(driverRepository.save(any(Driver.class))).thenReturn(saved);

        DriverResponse response = driverService.createDriver(request);

        assertEquals(saved.getId(), response.id());
        assertEquals("Roberto Mendoza", response.name());
        assertEquals("LIC-8841", response.licenseNumber());
        assertTrue(response.active());
        verify(driverRepository).save(any(Driver.class));
    }

    @Test
    void listsOnlyActiveDrivers() {
        Driver active = new Driver(UUID.randomUUID(), "Valeria Castro", "LIC-5209", true);
        when(driverRepository.findByActiveTrue()).thenReturn(List.of(active));

        List<DriverResponse> result = driverService.getActiveDrivers();

        assertEquals(1, result.size());
        assertEquals("Valeria Castro", result.get(0).name());
        verify(driverRepository).findByActiveTrue();
    }
}
