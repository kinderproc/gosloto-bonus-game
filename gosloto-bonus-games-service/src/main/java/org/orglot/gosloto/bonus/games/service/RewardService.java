package org.orglot.gosloto.bonus.games.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.gosloto.promo.PromoWalletGrpcClient;
import org.orglot.bonus.games.model.BonusGameType;
import org.orglot.bonus.games.model.PrizeSubType;
import org.orglot.bonus.games.model.puzzle.PuzzleItem;
import org.orglot.bonus.games.model.request.ApplyRewardUserData;
import org.orglot.bonus.games.model.response.PrizeType;
import org.orglot.bonus.games.model.response.Reward;
import org.orglot.gosloto.bonus.client.operation.bonusrefill.model.BonusRefillReason;
import org.orglot.gosloto.bonus.games.config.RefreshBeanConfiguration;
import org.orglot.gosloto.bonus.games.exception.IllegalProfileElementException;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.orglot.gosloto.bonus.games.model.prize.BonusGameRandom;
import org.orglot.gosloto.bonus.games.model.prize.BonusGameRandoms;
import org.orglot.gosloto.bonus.games.model.prize.Range;
import org.orglot.gosloto.bonus.games.service.puzzle.collection.UserPuzzleCollectionService;
import org.orglot.gosloto.bonus.games.service.puzzle.collection.UserPuzzleItemService;
import org.orglot.gosloto.bonus.games.service.strategy.nards.enums.NardsCombinationPrizeSubType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class RewardService {
  private static final int RANDOM_MIN = 1;
  private static final String AVATAR_TYPE = "avatar";
  private static final String FRAME_TYPE = "frame";

  private final PrizeService prizeService;
  private final UserPuzzleCollectionService puzzleCollectionService;
  private final PurchaseService purchaseService;
  private final BonusGameSettingsService bonusGameService;
  private final PaymentRulesService paymentRulesService;
  private final UserProfileService userProfileService;
  private final PromoWalletGrpcClient promoWalletGrpcClient;
  private final RefreshBeanConfiguration.RandomConfigsBean prizeCalculationProperties;
  private final UserPuzzleItemService userPuzzleItemService;
  private final DecorationNameResolver decorationNameResolver;
  private final Random random = new Random();

  public Flux<Reward> getRandomRewardsByRandomIds(List<Long> randomIds) {
    return Flux.fromIterable(randomIds)
        .flatMap(this::getRandomRewardByRandomId);
  }

  public Flux<Reward> getRandomRewardsByRandomIdForNards(long randomId) {
    return Mono.just(randomId)
        .flatMapMany(id -> Mono.justOrEmpty(prizeCalculationProperties.getRandoms())
            .mapNotNull(BonusGameRandoms::getRandoms)
            .flatMapMany(Flux::fromIterable)
            .filter(config -> id.equals(config.getId()))
            .flatMap(config -> Flux.fromIterable(config.getRanges())
                .next()
                .filter(range -> NardsCombinationPrizeSubType.isCombination(range.getPrizeSubType()))
                .flatMap(range -> Mono.justOrEmpty(calculateRange(config.getRangeLimit(), config.getRanges()))
                    .map(List::of)
                    .defaultIfEmpty(Collections.emptyList())
                )
                .defaultIfEmpty(config.getRanges())
                .flatMapMany(Flux::fromIterable)
            )
        )
        .flatMap(this::buildReward);
  }

  public Mono<Reward> getRandomRewardByRandomId(long randomId) {
    return Mono.just(randomId)
        .flatMap(id -> {
          var randomsConfig = prizeCalculationProperties.getRandoms();
          if (Objects.isNull(randomsConfig) || Objects.isNull(randomsConfig.getRandoms())) {
            log.warn("Null randomsConfig for get rewards");
            return Mono.just(Range.builder().count(0).prizeType("EMPTY").build());
          }
          var prizeCalculationConfig = randomsConfig.getRandoms().stream()
              .filter(config -> id.equals(config.getId()))
              .findFirst()
              .orElse(null);
          if (Objects.isNull(prizeCalculationConfig)) {
            log.warn("Null prizeCalculationConfig for get rewards");
            return Mono.just(Range.builder().count(0).prizeType("EMPTY").build());
          }
          var maxInterval = prizeCalculationConfig.getRangeLimit();
          var range = calculateRange(maxInterval, prizeCalculationConfig.getRanges());
          return Objects.nonNull(range) ? Mono.just(range) : Mono.just(Range.builder().count(0).prizeType("EMPTY").build());
        })
        .flatMap(this::buildReward)
        .map(this::enrichRewardData);
  }

  public Mono<Reward> getRewardByPrizeSubType(long randomId, PrizeSubType expectedPrizeSubType) {
    return Mono.just(randomId)
        .flatMap(id -> {
              var randomsConfig = prizeCalculationProperties.getRandoms();
              if (Objects.isNull(randomsConfig) || Objects.isNull(randomsConfig.getRandoms())) {
                log.warn("Null randomsConfig for get rewards");
                return Mono.just(Range.builder().count(0).prizeType("EMPTY").build());
              }
              var prizeCalculationConfig = randomsConfig.getRandoms().stream()
                  .filter(config -> id.equals(config.getId()))
                  .findFirst()
                  .orElse(null);
              if (Objects.isNull(prizeCalculationConfig)) {
                log.warn("Null prizeCalculationConfig for get rewards");
                return Mono.just(Range.builder().count(0).prizeType("EMPTY").build());
              }
              var result = prizeCalculationConfig.getRanges()
                  .stream()
                  .filter(range -> expectedPrizeSubType.name().equals(range.getPrizeSubType()))
                  .findFirst().orElse(Range.builder().count(0).prizeType("EMPTY").build());
              return Mono.just(result);
        })
        .flatMap(this::buildReward)
        .map(this::enrichRewardData);
  }

  /**
  * Получить сгенерированные награды и применить соответствующим образом пользователю
  *
  * @param userSession бонусная сессия пользователя
  * @param mobile      номер телефона пользователя
  * @return список наград примененных пользователю
  */
  public Mono<List<Reward>> getAndApplyRewards(UserSession userSession, String mobile) {
    var gameType = BonusGameType.valueOf(userSession.getGameType());
    var bet = BetDataService.fromJsonBetData(userSession.getBet(), BetDataService.BET_DATA_TYPE_REF);
    var modes = bonusGameService.getModes(gameType);
    var price = BetDataService.getBetPrice(bet, modes);
    return getAndApplyRewards(userSession, bet, gameType, mobile, price);
  }

  public Flux<Reward> getAndApplyRewards(List<Long> randomIds, ApplyRewardUserData applyRewardUserData) {
    return getRandomRewardsByRandomIds(randomIds)
        .filter(reward -> !PrizeType.EMPTY.equals(reward.getType()))
        .collectList()
        .flatMap(reward -> apply(reward, applyRewardUserData).collectList())
        .flatMapMany(Flux::fromIterable);
  }

  /**
   * Получить сгенерированные награды и применить соответствующим образом пользователю для типа лотерея
   *
   * @param userSession бонусная сессия пользователя
   * @param bet         данные ставки пользователя
   * @param gameType    тип игры
   * @param mobile      номер телефона пользователя
   * @param price       базовая цена билета
   * @return список наград примененных пользователю
   */
  public Mono<List<Reward>> getAndApplyRewards(UserSession userSession,
                                               Map<String, Object> bet,
                                               BonusGameType gameType,
                                               String mobile,
                                               Integer price) {
    if (Objects.isNull(price) || price.equals(BetDataService.DEFAULT_PRICE)) {
      return Mono.just(Collections.emptyList());
    }
    var randomRewardIds = prizeService
        .getRandomIds(gameType, BetDataService.getIntFromJsonString(bet.get(BetDataService.MODE)), price, false);
    return getRandomRewardsByRandomIds(randomRewardIds)
        .filter(reward -> !PrizeType.EMPTY.equals(reward.getType()))
        .collectList()
        .flatMap(rewards -> apply(rewards, ApplyRewardUserData.builder()
            .userId(userSession.getUserId())
            .mobile(mobile)
            .bonusGameSessionUUID(userSession.getUuid())
            .refillBonusDescription(userSession.getGameType())
            .refillBonusReason(BonusRefillReason.ZBONUS_SHOP.name())
            .build())
            .collectList());
  }

  public Mono<List<Integer>> getRewardRuleIds(UserSession userSession, boolean isWin) {
    List<Integer> modeRewardRuleIds = getModeRewardRuleIds(userSession);
    if (modeRewardRuleIds.isEmpty()) {
      return getPaymentRewardRuleIds(userSession, isWin)
          .collectList();
    }

    return getPaymentRewardRuleIds(userSession, isWin)
        .collectList()
        .map(paymentRewardRuleIds -> {
          var rewardRuleIds = new ArrayList<>(modeRewardRuleIds);
          paymentRewardRuleIds.stream()
              .filter(id -> !rewardRuleIds.contains(id))
              .forEach(rewardRuleIds::add);
          return rewardRuleIds;
        });
  }

  private List<Integer> getModeRewardRuleIds(UserSession userSession) {
    var gameType = BonusGameType.valueOf(userSession.getGameType());
    var bet = BetDataService.fromJsonBetData(userSession.getBet(), BetDataService.BET_DATA_TYPE_REF);
    var modes = bonusGameService.getModes(gameType);
    var price = BetDataService.getBetPrice(bet, modes);
    if (Objects.isNull(price) || price.equals(BetDataService.DEFAULT_PRICE)) {
      return List.of();
    }
    var randomRewardIds = prizeService
        .getRandomIds(gameType, BetDataService.getIntFromJsonString(bet.get(BetDataService.MODE)), price, false);
    if (randomRewardIds == null) {
      return List.of();
    }
    return randomRewardIds.stream()
        .map(Long::intValue)
        .toList();
  }

  private Flux<Integer> getPaymentRewardRuleIds(UserSession userSession, boolean isWin) {
    var bet = BetDataService.fromJsonBetData(userSession.getBet(), BetDataService.BET_DATA_TYPE_REF);
    int mode = BetDataService.getIntFromJsonString(bet.get(BetDataService.MODE));
    Object rawPrice = bet.get(BetDataService.MODE_PRICE) != null ? bet.get(BetDataService.MODE_PRICE) : bet.get(BetDataService.PRICE);
    if (rawPrice == null) {
      return Flux.empty();
    }

    int price = BetDataService.getIntFromJsonString(rawPrice);
    return paymentRulesService.getRulesByMnemonic(userSession.getGameType())
        .filter(rule -> {
          if (!Objects.equals(rule.getMode(), mode)) {
            return false;
          }
          if (StringUtils.isBlank(rule.getPaymentValue())) {
            return false;
          }
          return Objects.equals(Integer.valueOf(rule.getPaymentValue()), price);
        })
        .next()
        .flatMapMany(rule -> {
          List<Long> rewardRuleIds = isWin ? rule.getWinRewardRuleIds() : rule.getLoseRewardRuleIds();
          return rewardRuleIds == null ? Flux.empty() : Flux.fromIterable(rewardRuleIds);
        })
        .filterWhen(this::isAdditionalRewardRule)
        .map(Long::intValue);
  }

  private Mono<Boolean> isAdditionalRewardRule(Long rewardRuleId) {
    return getPossibleRewardsByRandomIds(List.of(rewardRuleId))
        .collectList()
        .map(rewards -> containsNonBonusLeafReward(rewards) && !containsBonusLeafReward(rewards));
  }

  private boolean containsNonBonusLeafReward(List<Reward> rewards) {
    return rewards.stream()
        .anyMatch(this::containsNonBonusLeafReward);
  }

  private boolean containsNonBonusLeafReward(Reward reward) {
    if (reward == null || reward.getType() == PrizeType.EMPTY) {
      return false;
    }

    List<Reward> possibleRewards = reward.getPossibleRewards();
    if (possibleRewards == null || possibleRewards.isEmpty()) {
      return reward.getType() != PrizeType.BONUS;
    }

    return possibleRewards.stream()
        .anyMatch(this::containsNonBonusLeafReward);
  }

  private boolean containsBonusLeafReward(List<Reward> rewards) {
    return rewards.stream()
        .anyMatch(this::containsBonusLeafReward);
  }

  private boolean containsBonusLeafReward(Reward reward) {
    if (reward == null || reward.getType() == PrizeType.EMPTY) {
      return false;
    }

    List<Reward> possibleRewards = reward.getPossibleRewards();
    if (possibleRewards == null || possibleRewards.isEmpty()) {
      return reward.getType() == PrizeType.BONUS;
    }

    return possibleRewards.stream()
        .anyMatch(this::containsBonusLeafReward);
  }

  public Flux<Reward> apply(List<Reward> rewards, ApplyRewardUserData applyRewardUserData) {
    return Flux.fromIterable(rewards)
        .flatMap(reward ->
            switch (reward.getType()) {
              case RANDOM_PUZZLE_ITEM_NOT_USED -> applyPuzzleItemReward(reward, applyRewardUserData.getUserId());
              case BONUS ->
                  applyBonusReward(reward, applyRewardUserData.getBonusGameSessionUUID(), applyRewardUserData.getMobile(),
                      applyRewardUserData.getRefillBonusReason(), applyRewardUserData.getRefillBonusDescription(),
                      applyRewardUserData.getRefillBonusLifeTime(), applyRewardUserData.getRefillBonusLifeTimeDays());
              case CURRENCY -> applyCurrencyReward(
                  reward,
                  applyRewardUserData.getUserId(),
                  applyRewardUserData.getRefillBonusDescription()
              );
              case PROFILE_ELEMENTS -> applyProfileElementsReward(reward, applyRewardUserData.getUserId());
              case TOYS, TOPPER, GIFT, GARLAND, ENVIRONMENT, PHYSICAL,
                   TREE, STRUCTURE, FLOWER, DECOR, INFRASTRUCTURE, ACCOMODATION, RECREATION, FUN,
                   BOOTS, SHORTS, TSHIRT, GAITERS, BALL -> Flux.just(reward);
              case ATTEMPT_AT_THE_PRIZE_GAME -> applyAttemptAtThePrizeGame(reward, applyRewardUserData.getUserId(),
                  applyRewardUserData.getBonusGameSessionUUID());
              default -> {
                  log.warn("not apply prize {}", reward.getType());
                  yield Flux.empty();
              }
            });
  }

  public Flux<Reward> getPossibleRewardsByRandomIds(List<Long> randomIds) {
    if (randomIds == null) {
      return Flux.empty();
    }
    Set<Long> allRandomIds = getAllRandomIdsFromConfig();
    return Flux.fromIterable(randomIds)
        .flatMap(id -> getPossibleRewardsByRandomId(id, allRandomIds));
  }

  private Set<Long> getAllRandomIdsFromConfig() {
    var randoms = prizeCalculationProperties.getRandoms();
    if (randoms == null || randoms.getRandoms() == null) {
      return Collections.emptySet();
    }
    return randoms.getRandoms().stream()
        .map(BonusGameRandom::getId)
        .filter(Objects::nonNull)
        .collect(Collectors.toSet());
  }

  @Transactional(transactionManager = "connectionFactoryTransactionManager")
  public Flux<Reward> applyPuzzleItemReward(Reward reward, long userId) {
    return determineARandomUserPuzzleItem(reward, userId)
        .flatMap(puzzleItem ->
            puzzleCollectionService.givePuzzleItemToUserWithPuzzleId(puzzleItem.getId(), puzzleItem.getPuzzleId(), userId)
                .map(randomPuzzleItemNotUsed -> fillRewardByPuzzleItemInfo(reward, puzzleItem))
        )
        .doOnError(error -> log.error("Error when applyPuzzleItemReward: {}", error.getMessage()))
        .onErrorResume(ex -> Mono.empty());
  }

  public Flux<PuzzleItem> determineARandomUserPuzzleItem(Reward reward, long userId) {
    return Objects.isNull(reward.getValue()) || reward.getValue() <= 0 ?
        Flux.empty() :
        Flux.range(0, reward.getValue().intValue())
            .flatMap(next -> userPuzzleItemService.getRandomNotUsed(userId, reward.getId()));
  }

  public Reward fillRewardByPuzzleItemInfo(Reward reward, PuzzleItem puzzleItem) {
    reward.setUrl(puzzleItem.getUrl());
    reward.setId(puzzleItem.getId());
    reward.setDescription(String.format(PrizeType.RANDOM_PUZZLE_ITEM_NOT_USED.getDescription(),
        puzzleItem.getPosition(), puzzleItem.getPuzzleName()));
    return reward;
  }

  private Flux<Reward> applyBonusReward(Reward reward, UUID sessionUUID, String mobile,
                                        String refillReason, String refillBonusDescription,
                                        Integer bonusLifeTimeMonths, Integer bonusLifeTimeDays) {
    return purchaseService.refillBonus(reward.getValue().intValue(), refillReason,
            mobile, sessionUUID, bonusLifeTimeMonths, bonusLifeTimeDays, refillBonusDescription)
        .filter(refillSuccess -> refillSuccess)
        .flatMap(result -> Mono.just(reward))
        .switchIfEmpty(Mono.defer(() -> {
          log.error("Error when refill bonus: {} {}", reward, mobile);
          return Mono.empty();
        }))
        .onErrorResume(ex -> {
          log.error("Error when applyBonusReward: {}", ex.getMessage());
          return Mono.empty();
        })
        .flux();
  }

  private Flux<Reward> applyCurrencyReward(Reward reward, long userId, String description) {
    return promoWalletGrpcClient.getPromotionOperation().changeWalletBalanceWithDescription(userId, reward.getPrizeSubType().name(),
            reward.getValue().intValue(), description)
        .filter(refillSuccess -> Boolean.TRUE)
        .flatMap(result -> Mono.just(reward))
        .doOnError(error -> log.error("Error when applyCurrency: {}", error.getMessage()))
        .onErrorResume(ex -> Mono.empty())
        .flux();
  }

  /**
   * Выдача награды в виде аватора или рамки пользователю
   *
   * @param reward Награда
   * @param userId ID пользователя
   * @return Выданная награда или empty(), если что-то пошло не так.
   */
  private Mono<Reward> applyProfileElementsReward(Reward reward, long userId) {
    if (reward.getPrizeSubType() == null) {
      log.warn("Error in applyProfileElementsReward(). " +
          "prizeSubType is null, expected AVATARS or FRAMES, userId: {}, reward: {}", userId, reward);
      return Mono.empty();
    }
    var elementType = switch (reward.getPrizeSubType()) {
      case AVATARS -> AVATAR_TYPE;
      case FRAMES -> FRAME_TYPE;
      default -> null;
    };
    if (elementType == null) {
      log.warn("Error in applyProfileElementsReward(). " +
          "Cannot determine element type by prizeSubType, expected AVATARS or FRAMES, userId: {}, reward: {}", userId, reward);
      return Mono.empty();
    }
    int elementId;
    try {
      elementId = reward.getId().intValue();
    } catch (NumberFormatException e) {
      log.warn("Error in applyProfileElementsReward(). " +
          "Expected number in id, userId: {}, reward: {}", userId, reward);
      return Mono.empty();
    }
    return userProfileService.addUserElement(userId, elementType, elementId)
        .thenReturn(reward)
        .flatMap(r -> userProfileService.getElementUrl(elementId).map(link -> {
          r.setUrl(link);
          return r;
        }))
        .doOnError(ex -> {
          if (ex instanceof IllegalProfileElementException) {
            log.warn("Can't add element to user: {}", ex.getMessage());
          } else {
            log.error("Error in userProfileService.addUserElement()", ex);
          }
        })
        .onErrorResume(ex -> Mono.empty());
  }

  private Mono<Reward> applyAttemptAtThePrizeGame(Reward reward, long userId, UUID sessionUUID) {
    return purchaseService.refillAttempt(userId, reward.getValue().intValue(), sessionUUID)
        .map(result -> reward)
        .doOnError(error -> log.error("Error when applyAttemptAtThePrizeGame: {}", error.getMessage()));
  }

  private Range calculateRange(Integer maxInterval, List<Range> rules) {
    var randomNumber = getRandomNumber(maxInterval);
    return rules.stream()
        .map(rule -> checkIfNumberIsWithinInterval(randomNumber, rule.getStart(), rule.getEnd()) ? rule : null)
        .filter(Objects::nonNull)
        .findFirst()
        .orElse(null);
  }

  private int getRandomNumber(Integer maxInterval) {
    return random.nextInt(maxInterval) + RANDOM_MIN;
  }

  private boolean checkIfNumberIsWithinInterval(int randomNumber, int begin, int end) {
    return randomNumber >= begin && randomNumber <= end;
  }

  private Mono<Reward> buildReward(Range range) {
    return switch (range.getPrizeType()) {
      case "RANDOM_PUZZLE_ITEM_NOT_USED" -> Mono.just(
          Reward.builder()
              //идентификатор редкости для выборки пазла
              .id(range.getPrizeId())
              .type(PrizeType.RANDOM_PUZZLE_ITEM_NOT_USED)
              .value((long) range.getCount())
              .build()
      );
      case "BONUS", "ATTEMPT_AT_THE_PRIZE_GAME" -> Mono.just(
          Reward.builder()
              .value((long) range.getCount())
              .type(PrizeType.valueOf(range.getPrizeType()))
              .build()
      );
      case "PROFILE_ELEMENTS" -> buildProfileElement(range);
      case "EMPTY" -> Mono.just(Reward.builder().value(0L).type(PrizeType.EMPTY).build());
      default -> Mono.just(
          Reward.builder()
              .prizeSubType(Objects.nonNull(range.getPrizeSubType()) ? PrizeSubType.valueOf(range.getPrizeSubType()) : null)
              .value((long) range.getCount())
              .type(PrizeType.valueOf(range.getPrizeType()))
              .id(Objects.nonNull(range.getPrizeId()) ? range.getPrizeId() : null)
              .build()
      );
    };
  }

  private Mono<Reward> buildProfileElement(Range range) {
    return Objects.isNull(range.getPrizeId()) ? Mono.just(Reward.builder()
        .prizeSubType(PrizeSubType.valueOf(range.getPrizeSubType()))
        .value((long) range.getCount())
        .type(PrizeType.valueOf(range.getPrizeType()))
        .build()) : Mono.just(Reward.builder()
            .prizeSubType(PrizeSubType.valueOf(range.getPrizeSubType()))
            .value((long) range.getCount())
            .type(PrizeType.valueOf(range.getPrizeType()))
            .id(range.getPrizeId())
            .build())
        .flatMap(reward -> userProfileService.getElementUrl(range.getPrizeId().intValue()).map(link -> {
          reward.setUrl(link);
          return reward;
        }));
  }

  private Reward enrichRewardData(Reward reward) {
    if (reward == null || reward.getType() == PrizeType.EMPTY) return reward;

    if (reward.getPrizeSubType() != null) {
      String name = decorationNameResolver.resolve(reward.getPrizeSubType().name());
      if (name != null && !name.isEmpty()) {
        reward.setName(name);
      }
    }

    return reward;
  }

  private Flux<Reward> getPossibleRewardsByRandomId(Long randomId,
                                                    Set<Long> allRandomIds) {
    if (randomId == null) {
      return Flux.empty();
    }
    return findRandomConfigById(randomId)
        .flatMapMany(cfg -> Flux.fromIterable(cfg.getRanges()))
        .flatMap(range -> {
          Long prizeId = range.getPrizeId();
          if (prizeId != null && allRandomIds.contains(prizeId)) {
            return buildRewardWithSubRewards(range)
                .flatMap(r ->
                    getPossibleRewardsByRandomId(prizeId, allRandomIds)
                        .collectList()
                        .map(subReward -> {
                          r.setPossibleRewards(subReward);
                          return r;
                        })
                )
                .flux();
          }
          return buildReward(range)
              .map(this::enrichRewardData)
              .map(r -> {
                r.setPossibleRewards(Collections.emptyList());
                return r;
              })
              .flux();
        });
  }

  private Mono<BonusGameRandom> findRandomConfigById(Long id) {
    return Mono.justOrEmpty(prizeCalculationProperties.getRandoms())
        .map(BonusGameRandoms::getRandoms)
        .flatMapMany(Flux::fromIterable)
        .filter(cfg -> id.equals(cfg.getId()))
        .next();
  }

  private Mono<Reward> buildRewardWithSubRewards(Range range) {
    return buildReward(range)
        .map(this::enrichRewardData)
        .map(reward -> {
          if (reward.getPossibleRewards() == null) {
            reward.setPossibleRewards(new ArrayList<>());
          }
          return reward;
        });
  }
}
