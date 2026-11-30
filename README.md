# Game-Store 프로젝트
- PlayStation 스토어 사이트를 참고해 만든, 할인 게임 관리 사이트입니다.
- 설계부터 구현까지 모두 담당했습니다.

## 운영 서버 주소
- [운영 서버 바로가기](https://game-store-181113656291.asia-northeast1.run.app/games/search-promotion)

## 기술 스택
| 구분 | 기술 |
|---|---|
| Backend | Java, Spring Boot, JPA, QueryDSL |
| Frontend | JavaScript, Thymeleaf |
| Database | MySQL |
| Infra | Google Cloud, TiDB Cloud|
| Test | K6|
| AI 도구 | Claude|

## 테이블 ERD
![게임스토어 ERD](./images/game-store.png)

<br>

## 할인 게임 검색 쿼리 최적화 (fetch join, exists, batch size, N+1)
**게임 데이터 정보**
- game: 555 행
- game_discount: 268 행
- game_genre: 815 행, UNIQUE KEY(game_id, genre_id)

**동작 순서**
1. **fetch join:** 일대일 관계인 game_discount를 join해 할인 중인 게임(약 268개)만 대상으로 삼고, 즉시 조회 하며 페이징 유지
2. **exists:** game(1):game_genre(N) 관계라 join하면 게임 행이 중복되어 페이징 정합성이 깨지므로, exists로 게임마다 조건에 맞는 행이 있는지만 확인
3. **batch size:** DTO 변환 시 game(1):N인 일대다 엔티티 데이터를 `default_batch_fetch_size`로 IN 쿼리로 실행 해 N+1을 방지
4. **OSIV 옵션:** false 적용으로 default_batch_fetch_size 대상은 @Transactional 내에서 조회 하도록 처리

| 설정 (페이징 18개 조회)| 실행된 쿼리 수 |
|---|---|
| batch size 미적용 | 할인 게임 조회 1번 + 게임별 플랫폼 조회 18번|
| batch size 적용 | 할인 게임 조회 1번 + 플랫폼 IN 쿼리 1번|
```java
public PageImpl<GamePromotionResponse> searchPromotionGame(Pageable pageable, GameDiscountSearchCondition condition) {

    List<Game> games = queryFactory.select(game)
            .from(game)
            .join(game.gameDiscount, gameDiscount).fetchJoin()
            .where(genreCondition(condition.getGenreIds())
                    // ... 플랫폼, 타입, 가격 조건 생략
             )
            .offset(pageable.getOffset())
            .limit(pageable.getPageSize())
            .fetch();
    
    List<GamePromotionResponse> contents = games.stream()
            .map(GamePromotionResponse::new)
            .toList();
    
    // return ...
}

private BooleanExpression genreCondition(List<Long> genreIds) {
    return JPAExpressions
            .selectOne()
            .from(gameGenre)
            .where( // UNIQUE KEY 인덱스 조회 적용
                    gameGenre.game.id.eq(game.id),
                    gameGenre.genre.id.in(genreIds)
            ).exists();
}
```

## 할인 게임 검색 쿼리 조회 방식에 따른 API 성능 지표 비교

**비교 대상**

| 구분 | 엔티티 조회 | DTO 조회 (프로젝션) |
|---|---|---|
| API | `GET /bench/promotion/entity` | `GET /bench/promotion/projection` |
| 조회 방식 | Game 엔티티 전체 조회 → DTO 변환 | 화면에 필요한 7개 컬럼만 조회 → DTO 조립 |
| 조회 컬럼 | 게임·할인 전체 (description 포함) | id, name, price 등 7개 |
| 연관 데이터(플랫폼) | 지연 로딩 + batch size로 자동 IN 조회 | 게임 ID로 직접 IN 조회 후 Map으로 조립 |
| 영속성 컨텍스트 | 엔티티를 1차 캐시에 올려 관리 | 관리하지 않음 |
| 코드 복잡도 | 낮음 | 높음 (조회 전용 클래스, 연관 데이터 수동 조립) |

- `description 필드`: 게임 상세 설명 (VARCHAR(2000)). 목록 화면에서는 쓰지 않지만 엔티티 조회 시 함께 조회됨
- 공통: 같은 검색 조건과 같은 응답 DTO를 사용하고, 두 방식 모두 `@Transactional(readOnly = true)` 적용
- 결과 요약: 엔티티 조회는 화면에 쓰지 않는 컬럼과 객체까지 만들고 관리해, 동시 요청이 몰리자 처리량이 약 3.7배 차이가 발생

**테스트 조건**
- 환경: MacBook Pro (8코어, 메모리 16GB)
- JVM 힙: 768MB (Cloud Run 운영 사양과 동일) 서버 1대
- Tomcat 스레드: 최대 200 (기본값) / DB 커넥션 풀: 최대 10 (기본값)
- 데이터: 할인 게임 268개 전체 조회, 응답 크기 약 66KB로 동일
- 부하: k6, 동시 사용자 0 → 200명 증가 후 1분 유지 (총 2분, 요청 간 대기 없음)
    - 테스트 스크립트: [k6/gameBench.js](./k6/gameBench.js)

**결과 지표**

| 지표 | 엔티티 조회 | DTO 조회 | 차이 |
|---|---|---|---|
| 초당 처리량 | 342.8건 | **1,279.4건** | **약 3.7배** |
| 평균 | 401.37ms | 107.40ms | 73% 감소 |
| 중앙값 | 507.91ms | 112.29ms | 78% 감소 |
| p95 | 708.04ms | 291.75ms | 59% 감소 |
| p99 | 1.18s | 446.80ms | 62% 감소 |
| 최대 | 2.95s | 1.30s | 56% 감소 |
| 에러율 | 0% | 0% | - |

**간략 코드**

```java
// 엔티티 조회: 영속성 컨텍스트에 엔티티가 올라가고, 프론트에서 쓰이지 않는 필드 값도 전부 조회
public PageImpl<GamePromotionResponse> searchPromotionGame(...) {

    List<Game> games = queryFactory
            .select(game)
            .from(game)
            .join(game.gameDiscount, gameDiscount).fetchJoin()
    //...
}

// DTO 조회 (프로젝션) 방식: 프론트에서 필요한 필드 값만 뽑아서 DTO로 조회
public PageImpl<GamePromotionResponse> searchPromotionGameProjection(...) {

    List<GamePromotionRow> rows = queryFactory
            .select(Projections.constructor(GamePromotionRow.class,
                        game.id, game.name, game.price
                        // ...
                    )
            ).from(game)
            // ...

    // 플랫폼 데이터 조회 후 조립 + GamePromotionResponse로 변환해 반환하는 코드 생략
}
```
