package com.mrlee.game_store.game.controller;

import com.mrlee.game_store.game.dto.request.GameDiscountSearchCondition;
import com.mrlee.game_store.game.dto.response.GamePromotionResponse;
import com.mrlee.game_store.game.service.GameBenchService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@Profile("local")
@RequiredArgsConstructor
@RequestMapping("/bench")
@RestController
public class GameBenchController {

    private final GameBenchService gameBenchService;

    @GetMapping("/promotion/entity")
    public List<GamePromotionResponse> entityTest(@PageableDefault(size = 18) Pageable pageable,
                                                  @ModelAttribute GameDiscountSearchCondition condition) {
        //long before = allocatedBytes();
        List<GamePromotionResponse> result = gameBenchService.entityTest(pageable, condition);
        //log.info("[entity] size={}, allocated={} KB", result.size(), (allocatedBytes() - before) / 1024);
        return result;
    }

    @GetMapping("/promotion/projection")
    public List<GamePromotionResponse> projectionTest(@PageableDefault(size = 18) Pageable pageable,
                                                      @ModelAttribute GameDiscountSearchCondition condition) {
        //long before = allocatedBytes();
        List<GamePromotionResponse> result = gameBenchService.projectionTest(pageable, condition);
        //log.info("[projection] size={}, allocated={} KB", result.size(), (allocatedBytes() - before) / 1024);
        return result;
    }

    private long allocatedBytes() {
        return ((com.sun.management.ThreadMXBean) java.lang.management.ManagementFactory.getThreadMXBean())
                .getCurrentThreadAllocatedBytes();
    }
}
