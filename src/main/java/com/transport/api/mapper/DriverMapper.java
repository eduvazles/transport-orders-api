package com.transport.api.mapper;

import com.transport.api.dto.CreateDriverRequest;
import com.transport.api.dto.DriverResponse;
import com.transport.api.entity.Driver;
import org.springframework.stereotype.Component;

@Component
public class DriverMapper {

    public Driver toEntity(CreateDriverRequest request) {
        Driver driver = new Driver();
        driver.setName(request.name().trim());
        driver.setLicenseNumber(request.licenseNumber().trim());
        driver.setActive(request.active() == null || request.active());
        return driver;
    }

    public DriverResponse toResponse(Driver driver) {
        return new DriverResponse(
                driver.getId(),
                driver.getName(),
                driver.getLicenseNumber(),
                driver.isActive()
        );
    }
}
