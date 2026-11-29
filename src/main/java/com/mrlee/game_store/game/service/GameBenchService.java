package com.mrlee.game_store.game.service;

import com.mrlee.game_store.game.dto.request.GameDiscountSearchCondition;
import com.mrlee.game_store.game.dto.response.GamePromotionResponse;
import com.mrlee.game_store.game.repository.query.GameQueryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Profile("local")
@Transactional(readOnly = true)
@RequiredArgsConstructor
@Service
public class GameBenchService {

    private final GameQueryRepository gameQueryRepository;

    public List<GamePromotionResponse> entityTest(Pageable pageable, GameDiscountSearchCondition condition) {
        return gameQueryRepository.searchPromotionGame(pageable, condition).getContent();
    }

    public List<GamePromotionResponse> projectionTest(Pageable pageable, GameDiscountSearchCondition condition) {
        return gameQueryRepository.searchPromotionGameProjection(pageable, condition).getContent();
    }
}
