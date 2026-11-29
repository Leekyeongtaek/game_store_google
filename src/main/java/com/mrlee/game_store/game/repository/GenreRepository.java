package com.mrlee.game_store.game.repository;

import com.mrlee.game_store.game.domain.Genre;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GenreRepository extends JpaRepository<Genre, Long> {
}
