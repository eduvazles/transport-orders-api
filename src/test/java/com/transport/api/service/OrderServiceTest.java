package com.transport.api.service;

import com.transport.api.dto.CreateOrderRequest;
import com.transport.api.dto.OrderResponse;
import com.transport.api.entity.Driver;
import com.transport.api.entity.Order;
import com.transport.api.entity.OrderStatus;
import com.transport.api.exception.BusinessException;
import com.transport.api.exception.ResourceNotFoundException;
import com.transport.api.mapper.DriverMapper;
import com.transport.api.mapper.OrderMapper;
import com.transport.api.repository.DriverRepository;
import com.transport.api.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private DriverRepository driverRepository;

    @TempDir
    Path tempDir;

    private OrderService orderService;

    @BeforeEach
    void setUp() {
        OrderMapper orderMapper = new OrderMapper(new DriverMapper());
        FileStorageService storageService = new FileStorageService(tempDir.toString());
        orderService = new OrderService(orderRepository, driverRepository, orderMapper, storageService);
    }

    @Test
    void createsOrderInCreatedStatus() {
        CreateOrderRequest request = new CreateOrderRequest("Queretaro", "Puebla");
        Order saved = sampleOrder(UUID.randomUUID(), OrderStatus.CREATED);
        when(orderRepository.save(any(Order.class))).thenReturn(saved);

        OrderResponse response = orderService.createOrder(request);

        assertEquals(OrderStatus.CREATED, response.status());
        assertEquals("Queretaro", response.origin());
        assertEquals("Puebla", response.destination());
    }

    @Test
    void throwsNotFoundWhenOrderDoesNotExist() {
        UUID id = UUID.randomUUID();
        when(orderRepository.findById(id)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> orderService.getOrderById(id));
    }

    @Test
    void allowsValidStatusTransitions() {
        UUID id = UUID.randomUUID();
        Order order = sampleOrder(id, OrderStatus.CREATED);
        when(orderRepository.findById(id)).thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        OrderResponse inTransit = orderService.updateStatus(id, OrderStatus.IN_TRANSIT);
        assertEquals(OrderStatus.IN_TRANSIT, inTransit.status());

        OrderResponse delivered = orderService.updateStatus(id, OrderStatus.DELIVERED);
        assertEquals(OrderStatus.DELIVERED, delivered.status());
    }

    @Test
    void rejectsInvalidStatusTransition() {
        UUID id = UUID.randomUUID();
        Order order = sampleOrder(id, OrderStatus.CREATED);
        when(orderRepository.findById(id)).thenReturn(Optional.of(order));

        assertThrows(BusinessException.class, () -> orderService.updateStatus(id, OrderStatus.DELIVERED));
    }

    @Test
    void assignsActiveDriverToCreatedOrder() {
        UUID orderId = UUID.randomUUID();
        UUID driverId = UUID.randomUUID();
        Order order = sampleOrder(orderId, OrderStatus.CREATED);
        Driver driver = new Driver(driverId, "Jorge Navarro", "LIC-4410", true);

        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));
        when(driverRepository.findById(driverId)).thenReturn(Optional.of(driver));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        OrderResponse response = orderService.assignDriver(orderId, driverId);

        assertNotNull(response.driver());
        assertEquals(driverId, response.driver().id());
    }

    @Test
    void rejectsInactiveDriverAssignment() {
        UUID orderId = UUID.randomUUID();
        UUID driverId = UUID.randomUUID();
        Order order = sampleOrder(orderId, OrderStatus.CREATED);
        Driver inactive = new Driver(driverId, "Jorge Navarro", "LIC-4410", false);

        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));
        when(driverRepository.findById(driverId)).thenReturn(Optional.of(inactive));

        assertThrows(BusinessException.class, () -> orderService.assignDriver(orderId, driverId));
    }

    @Test
    void rejectsAssignmentWhenOrderIsNotCreated() {
        UUID orderId = UUID.randomUUID();
        Order order = sampleOrder(orderId, OrderStatus.IN_TRANSIT);
        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

        assertThrows(BusinessException.class, () -> orderService.assignDriver(orderId, UUID.randomUUID()));
    }

    @Test
    void rejectsDocumentAttachmentWithoutDriver() {
        UUID orderId = UUID.randomUUID();
        Order order = sampleOrder(orderId, OrderStatus.CREATED);
        MockMultipartFile pdf = new MockMultipartFile("file", "carta.pdf", "application/pdf", "%PDF".getBytes());
        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

        assertThrows(BusinessException.class, () -> orderService.attachDocument(orderId, pdf));
    }

    @Test
    void storesPdfDocumentForAssignedOrder() {
        UUID orderId = UUID.randomUUID();
        Order order = sampleOrder(orderId, OrderStatus.CREATED);
        order.setDriver(new Driver(UUID.randomUUID(), "Jorge Navarro", "LIC-4410", true));
        MockMultipartFile pdf = new MockMultipartFile("file", "carta_porte.pdf", "application/pdf", "%PDF".getBytes());

        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        OrderResponse response = orderService.attachDocument(orderId, pdf);

        assertNotNull(response.documentPath());
        assertTrue(response.documentPath().endsWith(".pdf"));
    }

    @Test
    void rejectsNonPdfDocument() {
        UUID orderId = UUID.randomUUID();
        Order order = sampleOrder(orderId, OrderStatus.CREATED);
        order.setDriver(new Driver(UUID.randomUUID(), "Jorge Navarro", "LIC-4410", true));
        MockMultipartFile txt = new MockMultipartFile("file", "notas.txt", "text/plain", "hola".getBytes());
        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

        assertThrows(BusinessException.class, () -> orderService.attachDocument(orderId, txt));
    }

    @Test
    void storesPngImageForAssignedOrder() {
        UUID orderId = UUID.randomUUID();
        Order order = sampleOrder(orderId, OrderStatus.CREATED);
        order.setDriver(new Driver(UUID.randomUUID(), "Jorge Navarro", "LIC-4410", true));
        MockMultipartFile png = new MockMultipartFile("file", "carga.png", "image/png", "img".getBytes());

        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        OrderResponse response = orderService.attachImage(orderId, png);

        assertNotNull(response.imagePath());
        assertTrue(response.imagePath().endsWith(".png"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void filtersOrdersWithSpecification() {
        Order order = sampleOrder(UUID.randomUUID(), OrderStatus.CREATED);
        when(orderRepository.findAll(any(Specification.class))).thenReturn(List.of(order));

        List<OrderResponse> result = orderService.listOrders(OrderStatus.CREATED, null, "Queretaro", null);

        assertEquals(1, result.size());
        assertEquals(order.getId(), result.get(0).id());
    }

    private Order sampleOrder(UUID id, OrderStatus status) {
        Order order = new Order();
        order.setId(id);
        order.setStatus(status);
        order.setOrigin("Queretaro");
        order.setDestination("Puebla");
        order.setCreatedAt(LocalDateTime.now());
        order.setUpdatedAt(LocalDateTime.now());
        return order;
    }
}
