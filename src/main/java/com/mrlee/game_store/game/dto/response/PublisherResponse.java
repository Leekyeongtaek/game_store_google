package com.mrlee.game_store.game.dto.response;

import com.mrlee.game_store.game.domain.Publisher;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class PublisherResponse {
    private Long id;
    private String name;

    public PublisherResponse(Publisher publisher) {
        this.id = publisher.getId();
        this.name = publisher.getName();
    }
}
