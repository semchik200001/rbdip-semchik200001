package com.rbdip.bookstore.order;

import com.rbdip.bookstore.product.Product;
import com.rbdip.bookstore.product.ProductRepository;
import java.math.BigDecimal;
import org.springframework.context.ApplicationEventPublisher;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final PricingCalculator pricingCalculator = new PricingCalculator();

    private final ApplicationEventPublisher events;

    private final CustomerDirectory customers;

    public OrderService(
            CustomerDirectory customers,
            ApplicationEventPublisher events,
            ProductRepository productRepository,
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository) {
        this.customers = customers;
        this.events = events;
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
    }

    @Transactional
    public Order createOrder(CreateOrderRequest request) {
        OrderValidator.validate(request);
        List<Selection> selections = request.items().stream().map(this::resolve).toList();
        BigDecimal total = pricingCalculator.calculateOrderTotal(
                selections.stream().map(Selection::line).toList(), request.customerType(), request.couponCode());
        Order order = new Order(customers.resolve(request), "new");
        orderRepository.save(order);
        for (Selection selection : selections) {
            Product product = selection.product();
            orderItemRepository.save(new OrderItem(
                    order.getId(), product, selection.quantity()));
        }
        events.publishEvent(new OrderConfirmation.Placed(order.getId(), total));
        return order;
    }

    private Selection resolve(CreateOrderRequest.Item item) {
        Product product = productRepository.findById(item.productId())
                .orElseThrow(() -> new IllegalArgumentException("product " + item.productId() + " not found"));
        return new Selection(product, item.quantity() == null ? 1 : item.quantity());
    }

    private record Selection(Product product, int quantity) {
        PricingCalculator.LineItem line() {
            return new PricingCalculator.LineItem(product.getPrice(), quantity);
        }
    }
}
