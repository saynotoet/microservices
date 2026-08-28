package com.example.orderservice.service;

import com.example.orderservice.client.ProductClient;
import com.example.orderservice.client.UserClient;
import com.example.orderservice.dto.CreateOrderRequest;
import com.example.orderservice.dto.OrderResponse;
import com.example.orderservice.dto.ProductResponse;
import com.example.orderservice.dto.UserResponse;
import com.example.orderservice.entity.Order;
import com.example.orderservice.exception.ResourceNotFoundException;
import com.example.orderservice.exception.ServiceUnavailableException;
import com.example.orderservice.repository.OrderRepository;
import feign.FeignException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final UserClient userClient;
    private final ProductClient productClient;

    public OrderService(
            OrderRepository orderRepository,
            UserClient userClient,
            ProductClient productClient) {

        this.orderRepository = orderRepository;
        this.userClient = userClient;
        this.productClient = productClient;
    }
    public OrderResponse createOrder(CreateOrderRequest request) {

        UserResponse user;
        ProductResponse product;

        try {
            user = userClient.getUserById(request.getUserId());
        } catch (FeignException.NotFound ex) {
            throw new ResourceNotFoundException("User with id " + request.getUserId() + " not found");
        }
        catch (FeignException ex) {
            throw new ServiceUnavailableException("User Service is currently unavailable");
        }

        try {
            product = productClient.getProductById(request.getProductId());
        } catch (FeignException.NotFound ex) {
            throw new ResourceNotFoundException("Product with id " + request.getProductId() + " not found");
        }
        catch (FeignException ex) {
            throw new ServiceUnavailableException("Product Service is currently unavailable");
        }

        Order order = Order.builder()
                .userId(user.getId())
                .productId(product.getId())
                .quantity(request.getQuantity())
                .status("CREATED")
                .build();

        return mapToResponse(orderRepository.save(order));
    }

    public List<OrderResponse> getAllOrders() {

        return orderRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    public OrderResponse getOrderById(Long id) {

        Order order = orderRepository.findById(id)
                .orElse(null);

        if (order == null) {
            return null;
        }

        return mapToResponse(order);
    }

    private OrderResponse mapToResponse(Order order) {

        return new OrderResponse(
                order.getId(),
                order.getUserId(),
                order.getProductId(),
                order.getQuantity(),
                order.getStatus()
        );
    }
}