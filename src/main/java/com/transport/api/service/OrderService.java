package com.transport.api.service;

import com.transport.api.dto.CreateOrderRequest;
import com.transport.api.dto.OrderResponse;
import com.transport.api.entity.Driver;
import com.transport.api.entity.Order;
import com.transport.api.entity.OrderStatus;
import com.transport.api.exception.BusinessException;
import com.transport.api.exception.ResourceNotFoundException;
import com.transport.api.mapper.OrderMapper;
import com.transport.api.repository.DriverRepository;
import com.transport.api.repository.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.persistence.criteria.Predicate;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final OrderRepository orderRepository;
    private final DriverRepository driverRepository;
    private final OrderMapper orderMapper;
    private final FileStorageService fileStorageService;

    public OrderService(OrderRepository orderRepository,
                        DriverRepository driverRepository,
                        OrderMapper orderMapper,
                        FileStorageService fileStorageService) {
        this.orderRepository = orderRepository;
        this.driverRepository = driverRepository;
        this.orderMapper = orderMapper;
        this.fileStorageService = fileStorageService;
    }

    @Transactional
    public OrderResponse createOrder(CreateOrderRequest request) {
        Order saved = orderRepository.save(orderMapper.toEntity(request));
        log.info("Orden {} creada ({} -> {})", saved.getId(), saved.getOrigin(), saved.getDestination());
        return orderMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderById(UUID id) {
        return orderMapper.toResponse(findOrder(id));
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> listOrders(OrderStatus status, LocalDate date, String origin, String destination) {
        Specification<Order> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (date != null) {
                LocalDateTime from = date.atStartOfDay();
                LocalDateTime to = date.plusDays(1).atStartOfDay();
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), from));
                predicates.add(cb.lessThan(root.get("createdAt"), to));
            }
            if (origin != null && !origin.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("origin")), "%" + origin.trim().toLowerCase() + "%"));
            }
            if (destination != null && !destination.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("destination")), "%" + destination.trim().toLowerCase() + "%"));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return orderRepository.findAll(spec).stream()
                .map(orderMapper::toResponse)
                .toList();
    }

    @Transactional
    public OrderResponse updateStatus(UUID id, OrderStatus nextStatus) {
        Order order = findOrder(id);
        OrderStatus current = order.getStatus();
        if (!current.canTransitionTo(nextStatus)) {
            throw new BusinessException("No se puede cambiar el estado de " + current + " a " + nextStatus);
        }
        order.setStatus(nextStatus);
        Order saved = orderRepository.save(order);
        log.info("Orden {} cambio de {} a {}", saved.getId(), current, nextStatus);
        return orderMapper.toResponse(saved);
    }

    @Transactional
    public OrderResponse assignDriver(UUID orderId, UUID driverId) {
        Order order = findOrder(orderId);
        if (order.getStatus() != OrderStatus.CREATED) {
            throw new BusinessException("Solo se pueden asignar ordenes en estado CREATED");
        }
        Driver driver = driverRepository.findById(driverId)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontro el conductor " + driverId));
        if (!driver.isActive()) {
            throw new BusinessException("El conductor seleccionado no esta activo");
        }
        order.setDriver(driver);
        Order saved = orderRepository.save(order);
        log.info("Conductor {} asignado a la orden {}", driver.getId(), saved.getId());
        return orderMapper.toResponse(saved);
    }

    @Transactional
    public OrderResponse attachDocument(UUID orderId, MultipartFile file) {
        Order order = findAssignedOrder(orderId);
        String fileName = fileStorageService.storePdf(orderId, file);
        order.setDocumentPath(fileName);
        Order saved = orderRepository.save(order);
        log.info("PDF adjuntado a orden {}: {}", saved.getId(), fileName);
        return orderMapper.toResponse(saved);
    }

    @Transactional
    public OrderResponse attachImage(UUID orderId, MultipartFile file) {
        Order order = findAssignedOrder(orderId);
        String fileName = fileStorageService.storeImage(orderId, file);
        order.setImagePath(fileName);
        Order saved = orderRepository.save(order);
        log.info("Imagen adjuntada a orden {}: {}", saved.getId(), fileName);
        return orderMapper.toResponse(saved);
    }

    private Order findOrder(UUID id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontro la orden " + id));
    }

    private Order findAssignedOrder(UUID orderId) {
        Order order = findOrder(orderId);
        if (order.getDriver() == null) {
            throw new BusinessException("La orden no tiene un conductor asignado");
        }
        return order;
    }
}
