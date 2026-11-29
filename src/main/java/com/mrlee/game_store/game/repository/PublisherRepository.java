package com.mrlee.game_store.game.repository;

import com.mrlee.game_store.game.domain.Publisher;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PublisherRepository extends JpaRepository<Publisher, Long> {
}
