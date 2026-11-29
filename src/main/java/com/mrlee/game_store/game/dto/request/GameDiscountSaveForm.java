package com.mrlee.game_store.game.dto.request;

import com.mrlee.game_store.game.domain.GameDiscount;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@NoArgsConstructor
public class GameDiscountSaveForm {

    private Integer discountRate;
    private Integer discountPrice;
    private LocalDate startDate;
    private LocalDate endDate;

    public GameDiscount toEntity() {
        return GameDiscount.builder()
                .discountRate(discountRate)
                .discountPrice(discountPrice)
                .startDate(startDate)
                .endDate(endDate)
                .build();
    }
}
