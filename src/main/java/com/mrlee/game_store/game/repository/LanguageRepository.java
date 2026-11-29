package com.mrlee.game_store.game.repository;

import com.mrlee.game_store.game.domain.Language;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LanguageRepository extends JpaRepository<Language, Long> {
}
