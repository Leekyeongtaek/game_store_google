package com.mrlee.game_store.game.dto.response;

import com.mrlee.game_store.game.domain.GameType;
import lombok.Getter;

@Getter
public class GamePromotionRow {

    private final Long id;
    private final String name;
    private final int price;
    private final String coverImage;
    private final GameType type;
    private final int discountPrice;
    private final int discountRate;

    public GamePromotionRow(Long id, String name, int price, String coverImage, GameType type, int discountPrice, int discountRate) {
        this.id = id;
        this.name = name;
        this.price = price;
        this.coverImage = coverImage;
        this.type = type;
        this.discountPrice = discountPrice;
        this.discountRate = discountRate;
    }
}
