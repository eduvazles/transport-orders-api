package com.transport.api.mapper;

import com.transport.api.dto.CreateOrderRequest;
import com.transport.api.dto.DriverResponse;
import com.transport.api.dto.OrderResponse;
import com.transport.api.entity.Order;
import com.transport.api.entity.OrderStatus;
import org.springframework.stereotype.Component;

@Component
public class OrderMapper {

    private final DriverMapper driverMapper;

    public OrderMapper(DriverMapper driverMapper) {
        this.driverMapper = driverMapper;
    }

    public Order toEntity(CreateOrderRequest request) {
        Order order = new Order();
        order.setOrigin(request.origin().trim());
        order.setDestination(request.destination().trim());
        order.setStatus(OrderStatus.CREATED);
        return order;
    }

    public OrderResponse toResponse(Order order) {
        DriverResponse driver = order.getDriver() != null
                ? driverMapper.toResponse(order.getDriver())
                : null;

        return new OrderResponse(
                order.getId(),
                order.getStatus(),
                order.getOrigin(),
                order.getDestination(),
                order.getCreatedAt(),
                order.getUpdatedAt(),
                driver,
                order.getDocumentPath(),
                order.getImagePath()
        );
    }
}
