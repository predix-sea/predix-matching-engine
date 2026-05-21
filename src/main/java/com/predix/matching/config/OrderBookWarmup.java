package com.predix.matching.config;

import com.predix.matching.domain.entity.OrderEntity;
import com.predix.matching.domain.enums.OrderStatus;
import com.predix.matching.engine.MatchingEngine;
import com.predix.matching.engine.OrderBookRegistry;
import com.predix.matching.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderBookWarmup implements ApplicationRunner {

    private final OrderRepository orderRepository;
    private final OrderBookRegistry registry;

    @Override
    public void run(ApplicationArguments args) {
        List<OrderEntity> openOrders = orderRepository.findAll().stream()
                .filter(o -> o.getStatus() == OrderStatus.NEW || o.getStatus() == OrderStatus.PARTIAL)
                .toList();
        for (OrderEntity order : openOrders) {
            registry.getOrCreate(order.getMarketId(), order.getOutcomeId())
                    .addToBook(MatchingEngine.toBookOrder(order));
        }
        log.info("Order book warmup loaded {} open orders", openOrders.size());
    }
}
