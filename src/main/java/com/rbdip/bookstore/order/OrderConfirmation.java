package com.rbdip.bookstore.order;

import java.math.BigDecimal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
class OrderConfirmation {

    private static final Logger LOG = LoggerFactory.getLogger(OrderConfirmation.class);

    record Placed(Long orderId, BigDecimal total) {
    }

    @TransactionalEventListener
    public void send(Placed event) {
        LOG.info("[email] Order #{} for {} has been placed.", event.orderId(), event.total());
    }
}
