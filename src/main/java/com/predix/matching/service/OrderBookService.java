package com.predix.matching.service;

import com.predix.matching.controller.dto.DepthLevelResponse;
import com.predix.matching.controller.dto.OrderBookResponse;
import com.predix.matching.domain.entity.OrderBookEntity;
import com.predix.matching.domain.enums.OrderBookStatus;
import com.predix.matching.engine.InMemoryOrderBook;
import com.predix.matching.engine.OrderBookRegistry;
import com.predix.matching.repository.OrderBookRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class OrderBookService {

    private final OrderBookRepository orderBookRepository;
    private final OrderBookRegistry registry;
    private final DtoMapper dtoMapper;
    private final MarketLifecycleService marketLifecycleService;

    @Transactional
    public OrderBookEntity ensureOrderBook(String marketId, String outcomeId) {
        return orderBookRepository.findByMarketIdAndOutcomeId(marketId, outcomeId)
                .orElseGet(() -> {
                    registry.getOrCreate(marketId, outcomeId);
                    OrderBookEntity entity = OrderBookEntity.builder()
                            .marketId(marketId)
                            .outcomeId(outcomeId)
                            .status(OrderBookStatus.ACTIVE)
                            .build();
                    return orderBookRepository.save(entity);
                });
    }

    public OrderBookResponse getOrderBook(String marketId, String outcomeId) {
        marketLifecycleService.validateForQuery(marketId);
        OrderBookEntity entity = ensureOrderBook(marketId, outcomeId);
        return OrderBookResponse.builder()
                .marketId(entity.getMarketId())
                .outcomeId(entity.getOutcomeId())
                .status(entity.getStatus())
                .updatedAt(entity.getUpdatedAt())
                .depth(List.of())
                .build();
    }

    public List<DepthLevelResponse> getDepth(String marketId, String outcomeId, int levels) {
        marketLifecycleService.validateForQuery(marketId);
        ensureOrderBook(marketId, outcomeId);
        InMemoryOrderBook book = registry.getOrCreate(marketId, outcomeId);
        return book.getDepth(levels).stream().map(dtoMapper::toDepth).toList();
    }
}
