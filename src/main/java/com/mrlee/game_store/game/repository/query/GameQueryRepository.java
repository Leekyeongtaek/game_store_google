package com.mrlee.game_store.game.repository.query;

import com.mrlee.game_store.game.domain.Game;
import com.mrlee.game_store.game.domain.GameType;
import com.mrlee.game_store.game.domain.Publisher;
import com.mrlee.game_store.game.domain.QPlatform;
import com.mrlee.game_store.game.dto.request.GameDiscountSearchCondition;
import com.mrlee.game_store.game.dto.response.*;
import com.querydsl.core.Tuple;
import com.querydsl.core.types.Order;
import com.querydsl.core.types.OrderSpecifier;
import com.querydsl.core.types.Projections;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.jpa.JPAExpressions;
import com.querydsl.jpa.impl.JPAQueryFactory;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import static com.mrlee.game_store.game.domain.QGame.game;
import static com.mrlee.game_store.game.domain.QGameDiscount.gameDiscount;
import static com.mrlee.game_store.game.domain.QGameGenre.gameGenre;
import static com.mrlee.game_store.game.domain.QGamePlatform.gamePlatform;
import static com.mrlee.game_store.game.domain.QPlatform.platform;
import static com.mrlee.game_store.game.domain.QPublisher.publisher;

@Repository
public class GameQueryRepository {

    private final JPAQueryFactory queryFactory;

    public GameQueryRepository(JPAQueryFactory queryFactory) {
        this.queryFactory = queryFactory;
    }

    public PageImpl<GameListItem> findGameList(Pageable pageable) {
        List<GameListItem> gameListItems = queryFactory.select(new QGameListItem(game))
                .from(game)
                .orderBy(game.id.desc())
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();

        long totalCount = Optional.ofNullable(queryFactory.select(game.count())
                .from(game)
                .fetchOne()).orElse(0L);

        return new PageImpl<>(gameListItems, pageable, totalCount);
    }


    public PageImpl<GamePromotionResponse> searchPromotionGameProjection(Pageable pageable, GameDiscountSearchCondition condition) {

        List<GamePromotionRow> rows = queryFactory
                .select(Projections.constructor(GamePromotionRow.class,
                        game.id,
                        game.name,
                        game.price,
                        game.coverImage,
                        game.type,
                        gameDiscount.discountPrice,
                        gameDiscount.discountRate))
                .from(game)
                .join(game.gameDiscount, gameDiscount)
                .where(
                        genreCondition(condition.getGenreIds()),
                        platformCondition(condition.getPlatformIds()),
                        gameTypesIn(condition.getTypes()),
                        gameDiscountPriceCondition(condition.getWebBasePrices())
                )
                .orderBy(createPromotionOrderSpecifiers(pageable).toArray(new OrderSpecifier[0]))
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();

        long totalCount = countPromotionGame(condition);

        Map<Long, List<String>> platformMap = findPlatformNames(rows);

        List<GamePromotionResponse> contents = rows.stream()
                .map(row -> new GamePromotionResponse(row, platformMap.getOrDefault(row.getId(), List.of())))
                .toList();

        return new PageImpl<>(contents, pageable, totalCount);
    }

    private long countPromotionGame(GameDiscountSearchCondition condition) {
        return Optional.ofNullable(queryFactory.select(game.id.count())
                .from(game)
                .join(game.gameDiscount, gameDiscount)
                .where(
                        genreCondition(condition.getGenreIds()),
                        platformCondition(condition.getPlatformIds()),
                        gameTypesIn(condition.getTypes()),
                        gameDiscountPriceCondition(condition.getWebBasePrices())
                ).fetchOne()).orElse(0L);
    }

    private Map<Long, List<String>> findPlatformNames(List<GamePromotionRow> rows) {
        if (rows.isEmpty()) {
            return Map.of(); // NPE 방지
        }

        List<Long> gameIds = rows.stream().map(GamePromotionRow::getId).toList();

        List<Tuple> tuples = queryFactory
                .select(gamePlatform.game.id, platform.name)
                .from(gamePlatform)
                .join(gamePlatform.platform, platform)
                .where(gamePlatform.game.id.in(gameIds))
                .orderBy(gamePlatform.id.asc())
                .fetch();

        return tuples.stream()
                .collect(Collectors.groupingBy(
                        t -> t.get(gamePlatform.game.id),
                        Collectors.mapping(t -> t.get(platform.name), Collectors.toList())));
    }

    public PageImpl<GamePromotionResponse> searchPromotionGame(Pageable pageable, GameDiscountSearchCondition condition) {

        List<Game> games = queryFactory.select(game)
                .from(game)
                .join(game.gameDiscount, gameDiscount).fetchJoin()
                .where(
                        genreCondition(condition.getGenreIds()),
                        platformCondition(condition.getPlatformIds()),
                        gameTypesIn(condition.getTypes()),
                        gameDiscountPriceCondition(condition.getWebBasePrices())
                )
                .orderBy(createPromotionOrderSpecifiers(pageable).toArray(new OrderSpecifier[0]))
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();

        long totalCount = countPromotionGame(condition);

        List<GamePromotionResponse> contents = games.stream()
                .map(GamePromotionResponse::new)
                .toList();

        return new PageImpl<>(contents, pageable, totalCount);
    }

    private List<OrderSpecifier<?>> createPromotionOrderSpecifiers(Pageable pageable) {
        List<OrderSpecifier<?>> orders = new ArrayList<>();

        if (!pageable.getSort().isSorted()) {
            orders.add(new OrderSpecifier<>(Order.DESC, game.id));
            return orders;
        }

        pageable.getSort().forEach(order -> {
            String property = order.getProperty();
            Order direction = order.isAscending() ? Order.ASC : Order.DESC;
            switch (property) {
                case "name" -> orders.add(new OrderSpecifier<>(direction, game.name));
                case "releaseDate" -> orders.add(new OrderSpecifier<>(direction, game.releaseDate));
                case "discountPrice" -> orders.add(new OrderSpecifier<>(direction, gameDiscount.discountPrice));
                default -> throw new IllegalArgumentException("지원하지 않는 정렬 방식입니다.");
            }
        });

        return orders;
    }

    private BooleanExpression genreCondition(List<Long> genreIds) {
        if (genreIds == null || genreIds.isEmpty()) {
            return null;
        }

        return JPAExpressions
                .selectOne()
                .from(gameGenre)
                .where(
                        gameGenre.game.id.eq(game.id),
                        gameGenre.genre.id.in(genreIds)
                ).exists();
    }

    private BooleanExpression platformCondition(List<Long> platformIds) {
        if (platformIds == null || platformIds.isEmpty()) {
            return null;
        }

        return JPAExpressions
                .selectOne()
                .from(gamePlatform)
                .where(
                        gamePlatform.game.id.eq(game.id),
                        gamePlatform.platform.id.in(platformIds)
                )
                .exists();
    }

    private BooleanExpression gameTypesIn(List<GameType> types) {
        return types.isEmpty() ? null : game.type.in(types);
    }

    private BooleanExpression gameDiscountPriceCondition(List<String> webBasePrices) {
        if (webBasePrices == null || webBasePrices.isEmpty()) {
            return null;
        }

        BooleanExpression condition = null;

        for (String webBasePrice : webBasePrices) {
            String[] split = webBasePrice.split("-");
            int minDiscountPrice = Integer.parseInt(split[0]);
            int maxDiscountPrice = Integer.parseInt(split[1]);

            BooleanExpression rangeCondition = gameDiscount.discountPrice.between(minDiscountPrice, maxDiscountPrice);

            condition = (condition == null) ? rangeCondition : condition.or(rangeCondition);
        }

        return condition;
    }

    public GameDetailsResponse getGameDetails(Long gameId) {
        Game fetchedGame = queryFactory.select(game)
                .from(game)
                .leftJoin(game.gameDiscount, gameDiscount).fetchJoin()
                .where(game.id.eq(gameId))
                .fetchOne();

        List<Game> fetchedGames = queryFactory.select(game)
                .from(game)
                .leftJoin(game.gameDiscount, gameDiscount).fetchJoin()
                .where(game.gameGroupId.eq(fetchedGame.getGameGroupId()))
                .fetch();

        Publisher fetchedPublisher = queryFactory
                .selectFrom(publisher)
                .where(publisher.id.eq(fetchedGame.getPublisherId()))
                .fetchOne();

        return new GameDetailsResponse(fetchedGame, fetchedPublisher, fetchedGames);
    }
}
