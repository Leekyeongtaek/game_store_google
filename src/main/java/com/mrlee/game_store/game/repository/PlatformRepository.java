package com.mrlee.game_store.game.repository;

import com.mrlee.game_store.game.domain.Platform;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlatformRepository extends JpaRepository<Platform, Long> {
}
