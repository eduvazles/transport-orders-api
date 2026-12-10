package com.transport.api.controller;

import com.transport.api.dto.AssignDriverRequest;
import com.transport.api.dto.CreateOrderRequest;
import com.transport.api.dto.OrderResponse;
import com.transport.api.dto.UpdateOrderStatusRequest;
import com.transport.api.entity.OrderStatus;
import com.transport.api.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/orders")
@Tag(name = "Orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    @Operation(summary = "Crear orden")
    public ResponseEntity<OrderResponse> createOrder(@Valid @RequestBody CreateOrderRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(orderService.createOrder(request));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalle de orden")
    public ResponseEntity<OrderResponse> getOrderById(@PathVariable UUID id) {
        return ResponseEntity.ok(orderService.getOrderById(id));
    }

    @GetMapping
    @Operation(summary = "Buscar ordenes")
    public ResponseEntity<List<OrderResponse>> listOrders(
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) String origin,
            @RequestParam(required = false) String destination) {
        return ResponseEntity.ok(orderService.listOrders(status, date, origin, destination));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Actualizar estado de orden")
    public ResponseEntity<OrderResponse> updateStatus(@PathVariable UUID id,
            @Valid @RequestBody UpdateOrderStatusRequest request) {
        return ResponseEntity.ok(orderService.updateStatus(id, request.status()));
    }

    @PostMapping("/{id}/assign")
    @Operation(summary = "Asignar conductor a orden")
    public ResponseEntity<OrderResponse> assignDriver(@PathVariable UUID id,
            @Valid @RequestBody AssignDriverRequest request) {
        return ResponseEntity.ok(orderService.assignDriver(id, request.driverId()));
    }

    @PostMapping(value = "/{id}/assignment/document", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Subir pdf")
    public ResponseEntity<OrderResponse> attachDocument(@PathVariable UUID id,
            @RequestPart("file") MultipartFile file) {
        return ResponseEntity.ok(orderService.attachDocument(id, file));
    }

    @PostMapping(value = "/{id}/assignment/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Subir imagen")
    public ResponseEntity<OrderResponse> attachImage(@PathVariable UUID id,
            @RequestPart("file") MultipartFile file) {
        return ResponseEntity.ok(orderService.attachImage(id, file));
    }
}
