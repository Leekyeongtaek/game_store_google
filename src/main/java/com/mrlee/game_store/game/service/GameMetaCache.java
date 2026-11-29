package com.mrlee.game_store.game.service;

import com.mrlee.game_store.game.domain.GameGroup;
import com.mrlee.game_store.game.domain.GameType;
import com.mrlee.game_store.game.dto.response.*;
import com.mrlee.game_store.game.repository.*;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GameMetaCache {

    private static final Map<String, String> GAME_TYPES = createGameTypes();
    private static final Map<String, String> WEB_BASE_PRICES = createWebBasePrices();

    private final PublisherRepository publisherRepository;
    private final LanguageRepository languageRepository;
    private final PlatformRepository platformRepository;
    private final GenreRepository genreRepository;
    private final GameGroupRepository gameGroupRepository;

    @Cacheable("gameGroups")
    public List<GameGroupResponse> getCacheGameGroups() {
        return gameGroupRepository.findAll().stream()
                .sorted(Comparator.comparing(GameGroup::getName))
                .map(GameGroupResponse::new)
                .toList();
    }

    @Cacheable("genres")
    public List<GenreResponse> getCacheGenres() {
        return genreRepository.findAll().stream()
                .map(GenreResponse::new)
                .sorted(Comparator.comparing(GenreResponse::getName))
                .toList();
    }

    @Cacheable("platforms")
    public List<PlatformResponse> getCachePlatforms() {
        return platformRepository.findAll().stream()
                .map(PlatformResponse::new)
                .toList();
    }

    @Cacheable("languages")
    public List<LanguageResponse> getCacheLanguages() {
        return languageRepository.findAll().stream()
                .map(LanguageResponse::new)
                .sorted(Comparator.comparing(LanguageResponse::getName))
                .toList();
    }

    @Cacheable("publishers")
    public List<PublisherResponse> getCachePublishers() {
        return publisherRepository.findAll().stream()
                .map(PublisherResponse::new)
                .sorted(Comparator.comparing(PublisherResponse::getName))
                .toList();
    }

    public Map<String, String> getGameTypes() {
        return GAME_TYPES;
    }

    public Map<String, String> getWebBasePrices() {
        return WEB_BASE_PRICES;
    }

    private static Map<String, String> createGameTypes() {
        Map<String, String> map = new LinkedHashMap<>();
        for (GameType gameType : GameType.values()) {
            map.put(gameType.name(), gameType.getKoreanName());
        }
        return Collections.unmodifiableMap(map);
    }

    private static Map<String, String> createWebBasePrices() {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("0-4999", "4,999원 이하");
        map.put("5000-9999", "5,000원 - 9,999원");
        map.put("10000-19999", "10,000원 - 19,999원");
        map.put("20000-49999", "20,000원 - 49,999원");
        map.put("50000-999999", "50,000원 이상");
        return Collections.unmodifiableMap(map);
    }
}
