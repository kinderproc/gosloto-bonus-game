package org.orglot.gosloto.bonus.games.service.game.buy;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.gosloto.bonus.accrual.GrpcGoslotoAccrualClient;
import org.orglot.bonus.games.model.request.BonusGameBuy;
import org.orglot.bonus.games.model.request.BonusGameBuyCoupon;
import org.orglot.bonus.games.model.response.BonusGameBuyStatus;
import org.orglot.bonus.games.model.response.LastSession;
import org.orglot.bonus.games.model.response.LotteryDrawInfo;
import org.orglot.bonus.games.model.response.PrizeType;
import org.orglot.bonus.games.model.response.PurchaseStatus;
import org.orglot.gosloto.bonus.games.config.RefreshBeanConfiguration;
import org.orglot.gosloto.bonus.games.mapper.JsonMapper;
import org.orglot.gosloto.bonus.games.model.CellReward;
import org.orglot.gosloto.bonus.games.model.CouponCellRewards;
import org.orglot.gosloto.bonus.games.model.CouponCombination;
import org.orglot.gosloto.bonus.games.model.VisualisationUserGameEntity;
import org.orglot.gosloto.bonus.games.properties.AppProperties;
import org.orglot.gosloto.bonus.games.service.BonusGameSettingsService;
import org.orglot.gosloto.bonus.games.service.PaymentRulesService;
import org.orglot.gosloto.bonus.games.service.PrizeService;
import org.orglot.gosloto.bonus.games.service.RewardService;
import org.orglot.gosloto.bonus.games.service.UserSessionService;
import org.orglot.gosloto.bonus.games.service.VisualisationRedisService;
import org.orglot.gosloto.bonus.games.service.VisualisationUserGameService;
import org.orglot.gosloto.bonus.games.service.puzzle.collection.UserPuzzleCollectionService;
import org.orglot.gosloto.bonus.games.service.strategy.BonusGameBuyExecuteStrategy;
import org.orglot.gosloto.components.log.LogRepository;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Сервис "покупки" предназначенный специально для призов под ячейками
 * все игры в рамках нее бесплатные, основная логика лежит в работе с сессиями
 */
@Service
@Slf4j
public class BingoStepGameBuyService extends DefaultBuyService {

  private static final int SESSION_EXPIRATION_DAYS = 42;

  private final VisualisationUserGameService visualisationUserGameService;
  private final VisualisationRedisService visualisationRedisService;
  private final PaymentRulesService paymentRulesService;
  private final RewardService rewardService;
  private final Random random;
  private final RefreshBeanConfiguration.BingoStepProgressBarBean progressBarConfig;

  public BingoStepGameBuyService(UserSessionService userSessionService,
                                 LogRepository logRepository,
                                 RewardService rewardService,
                                 PrizeService prizeService,
                                 BonusGameSettingsService bonusGameSettingsService,
                                 List<BonusGameBuyExecuteStrategy> bonusGameTypeBonusGameBuyExecuteStrategyList,
                                 UserPuzzleCollectionService userPuzzleCollectionService,
                                 GrpcGoslotoAccrualClient grpcGoslotoAccrualClient,
                                 PaymentRulesService paymentRulesService,
                                 VisualisationUserGameService visualisationUserGameService,
                                 VisualisationRedisService visualisationRedisService,
                                 AppProperties appProperties,
                                 RefreshBeanConfiguration.BingoStepProgressBarBean progressBarConfig) {
    super(userSessionService, logRepository, rewardService, prizeService, bonusGameSettingsService,
        bonusGameTypeBonusGameBuyExecuteStrategyList, userPuzzleCollectionService,
        grpcGoslotoAccrualClient, paymentRulesService, appProperties);
    this.visualisationUserGameService = visualisationUserGameService;
    this.visualisationRedisService = visualisationRedisService;
    this.paymentRulesService = paymentRulesService;
    this.rewardService = rewardService;
    this.random = new Random();
    this.progressBarConfig = progressBarConfig;
  }

  @Override
  public Mono<BonusGameBuyStatus> buyGame(BonusGameBuy gameBuy, Double price, boolean needConsume) {
    return Mono.defer(() -> {
          var validate = validateGameBuy(gameBuy);
          if (StringUtils.isNotBlank(validate)) {
            return Mono.just(BonusGameBuyStatus.error(validate));
          }
          var userId = Long.valueOf(gameBuy.getUserId());
          var gameType = gameBuy.getGameType();
          var drawId = gameBuy.getGameData().getDrawId();
          return visualisationUserGameService.getVisualisationUserGameSession(userId, gameType)
              .flatMap(existingSession -> handleExistingSession(existingSession, userId, gameBuy.getGameData().getDrawId()))
              .switchIfEmpty(Mono.defer(() -> createNewSession(gameBuy, userId, gameType, drawId)));
        })
        .doOnError(error -> log.error("Error in BingoStepGameBuyService.buyGame: {}", error.getMessage()));
  }

  private Mono<BonusGameBuyStatus> handleExistingSession(VisualisationUserGameEntity existingSession, Long userId, Long drawId) {
    var sessionId = existingSession.getSessionId();
    if (isSessionExpired(existingSession)) {
      log.info("Session {} expired", sessionId);
      return expireSessionAndCleanup(existingSession, userId)
          .then(Mono.empty());
    }

    return handleState(existingSession, userId, drawId);
  }

  private boolean isSessionExpired(VisualisationUserGameEntity session) {
    if (session.getCreatedDate() == null) {
      return true;
    }
    var daysSinceCreation = Duration.between(
        session.getCreatedDate().toInstant(), Instant.now()
    ).toDays();
    return daysSinceCreation > SESSION_EXPIRATION_DAYS;
  }

  private Mono<Void> expireSessionAndCleanup(VisualisationUserGameEntity session, Long userId) {
    var sessionId = session.getSessionId();
    return visualisationUserGameService.updateStatus(session.getId(), "SUCCESS")
        .then(visualisationRedisService.cleanupSession(sessionId, userId))
        .doOnSuccess(v -> log.info("Session {} marked as expired, Redis cleaned", sessionId));
  }

  private Mono<BonusGameBuyStatus> handleState(VisualisationUserGameEntity session, Long userId, Long drawId) {
    var sessionId = session.getSessionId();
    var sessionUUID = UUID.fromString(sessionId);
    var allBarcodes = extractBarcodes(session);
    return visualisationRedisService.sessionLockExists(sessionId, userId)
        .flatMap(lockExists -> {
          if (lockExists) {
            return visualisationRedisService.refreshSessionTTL(sessionId, userId, allBarcodes)
                .then(Mono.zip(
                    visualisationRedisService.getDrawStep(sessionId, session.getDrawId()),
                    visualisationRedisService.getDrawNumber(sessionId, session.getDrawId()),
                    buildDrawInfo(session)
                ))
                .map(tuple -> buildBuyStatusWithLastSession(
                    sessionUUID, session, allBarcodes,
                    tuple.getT1(), tuple.getT2(), tuple.getT3(), drawId, true));
          } else {
            log.debug("Session {} not in Redis, recovering from DB", sessionId);
            return buildDrawInfo(session).flatMap(drawinfo ->
                recoverRedisFromDb(session, userId)
                .thenReturn(buildBuyStatusWithLastSession(
                    sessionUUID, session, null, null, null, drawinfo, drawId, false)));
          }
        });
  }

  private Mono<Void> recoverRedisFromDb(VisualisationUserGameEntity session, Long userId) {
    var sessionId = session.getSessionId();
    return Mono.fromCallable(() -> {
          List<CouponCombination> combinations = JsonMapper.MAPPER.readValue(
              session.getCombinations(), new TypeReference<List<CouponCombination>>() {
              });
          List<CouponCellRewards> cellRewardsList = JsonMapper.MAPPER.readValue(
              session.getCellRewards(), new TypeReference<List<CouponCellRewards>>() {
              });
          Map<String, Set<Integer>> prizeNumbersByBarcode = new HashMap<>();
          for (var coupon : cellRewardsList) {
            if (coupon.getCells() != null) {
              Set<Integer> prizeNums = coupon.getCells().stream()
                  .map(CellReward::getNumber)
                  .collect(Collectors.toSet());
              prizeNumbersByBarcode.put(coupon.getBarCode(), prizeNums);
            }
          }
          return combinations.stream()
              .map(combo -> {
                var ticketNumbers = combo.getNumbers().stream()
                    .mapToInt(Integer::intValue)
                    .toArray();
                Set<Integer> prizes = prizeNumbersByBarcode
                    .getOrDefault(combo.getBarCode(), Set.of());
                int[] prizeNumbers = new int[ticketNumbers.length];
                for (int i = 0; i < ticketNumbers.length; i++) {
                  prizeNumbers[i] = prizes.contains(ticketNumbers[i]) ? 1 : 0;
                }
                return new VisualisationRedisService.TicketRedisData(
                    combo.getBarCode(), new int[0], ticketNumbers, prizeNumbers);
              })
              .toList();
        })
        .flatMap(tickets -> {
          var progressBarLevels = progressBarConfig.prizesListForDay(session.getGameType(), currentDayOfWeek());
          return visualisationRedisService.initSession(sessionId, userId, progressBarLevels, tickets);
        })
        .doOnError(e -> log.error("Failed to parse combinations/cellRewards for session {}: {}",
            sessionId, e.getMessage()));
  }

  private Mono<BonusGameBuyStatus> createNewSession(BonusGameBuy gameBuy,
                                                    Long userId,
                                                    String gameType,
                                                    Long drawId) {
    return visualisationRedisService.launchLock(gameType, userId)
        .flatMap(acquired -> {
          if (!acquired) {
            log.warn("Duplicate launch for gameType={}, userId={}", gameType, userId);
            return Mono.just(BonusGameBuyStatus.error("request.already.processing"));
          }
          return visualisationUserGameService.findStatusByUserIdAndDrawId(userId, drawId)
              .flatMap(status -> {
                if ("SUCCESS".equals(status)) {
                  log.warn("Draw already played for user={}, drawId={}", userId, drawId);
                  return Mono.just(BonusGameBuyStatus.error("session.already.exists"));
                }
                return visualisationUserGameService.getVisualisationUserGameSession(userId, gameType)
                    .map(session -> new BonusGameBuyStatus(
                        PurchaseStatus.SUCCESS,
                        UUID.fromString(session.getSessionId())));
              })
              .switchIfEmpty(Mono.defer(() -> doCreateSession(gameBuy, userId, gameType, drawId)));
        })
        .doFinally(signal ->
            visualisationRedisService.releaseLaunchLock(gameType, userId)
                .doOnError(e ->
                    log.error("Failed when releaseLaunchLock for gameType={}, userId={}: {}", gameType, userId, e.getMessage()))
                .subscribe()
        );
  }

  private Mono<BonusGameBuyStatus> doCreateSession(BonusGameBuy gameBuy,
                                                   Long userId,
                                                   String gameType,
                                                   Long drawId) {
    var sessionUUID = UUID.randomUUID();
    var sessionId = sessionUUID.toString();
    var combinations = buildCombinations(gameBuy);
    String combinationsJson;
    try {
      combinationsJson = JsonMapper.MAPPER.writeValueAsString(combinations);
    } catch (JsonProcessingException e) {
      return Mono.error(new RuntimeException("Failed to serialize combinations", e));
    }
    return paymentRulesService.getRulesByMnemonic(gameType)
        .collectList()
        .flatMap(rulesList -> {
          var visualizationActive = rulesList.stream()
              .anyMatch(r -> Boolean.TRUE.equals(r.getVisualizations()));
          if (!visualizationActive) {
            return Mono.just(new BonusGameBuyStatus("visualisation.not.active"));
          }
          var allRewardRuleIds = rulesList.stream()
              .flatMap(rule -> rule.getVisualisationRewardRuleIds().stream())
              .toList();
          var levels = progressBarConfig.prizesListForDay(gameBuy.getGameType(), currentDayOfWeek());
          var barcodeCount = gameBuy.getGameData().getCoupons().size();
          return generateCellRewards(gameBuy, allRewardRuleIds)
              .flatMap(cellRewardsList -> {
                var initialStateByLevel = applyRealPrizeBars(
                    cellRewardsList, gameBuy, levels, allRewardRuleIds, barcodeCount);
                String cellRewardsJson;
                try {
                  cellRewardsJson = JsonMapper.MAPPER.writeValueAsString(cellRewardsList);
                } catch (JsonProcessingException e) {
                  return Mono.error(new RuntimeException("Failed to serialize cell_rewards", e));
                }
                var entity = VisualisationUserGameEntity.builder()
                    .sessionId(sessionId)
                    .gameType(gameType)
                    .userId(userId)
                    .drawId(drawId)
                    .combinations(combinationsJson)
                    .cellRewards(cellRewardsJson)
                    .rewards(null)
                    .status("START")
                    .build();
                var ticketRedisData = buildTicketRedisData(gameBuy, cellRewardsList);
                var winNumbers = gameBuy.getGameData().getWinNumbers();
                Mono<Void> saveWinNumbers = visualisationRedisService.saveDrawNumbers(gameType, drawId, winNumbers);
                return visualisationUserGameService.save(entity)
                    .then(visualisationRedisService.initSession(
                        sessionId,
                        userId,
                        levels,
                        ticketRedisData,
                        initialStateByLevel
                    ))
                    .then(saveWinNumbers)
                    .thenReturn(new BonusGameBuyStatus(PurchaseStatus.SUCCESS, sessionUUID));
              });
        })
        .doOnSuccess(s -> log.debug(
            "Created visualization session: sessionId={}, userId={}, drawId={}",
            sessionId, userId, drawId
        ));
  }

  private List<VisualisationRedisService.TicketRedisData> buildTicketRedisData(
      BonusGameBuy gameBuy,
      List<Map<String, Object>> cellRewardsList) {
    Map<String, Set<Integer>> prizeNumbersByBarcode = new HashMap<>();
    for (var couponRewards : cellRewardsList) {
      String barCode = (String) couponRewards.get("barCode");
      List<Map<String, Object>> cells = (List<Map<String, Object>>) couponRewards.get("cells");
      Set<Integer> prizeNums = cells.stream()
          .map(cell -> (Integer) cell.get("number"))
          .collect(Collectors.toSet());
      prizeNumbersByBarcode.put(barCode, prizeNums);
    }
    return gameBuy.getGameData().getCoupons().stream()
        .map(coupon -> {
          var barCode = coupon.getBarcode().toString();
          var ticketNumbers = coupon.getCombination().stream()
              .mapToInt(Integer::intValue)
              .toArray();
          Set<Integer> prizes = prizeNumbersByBarcode
              .getOrDefault(barCode, Set.of());
          int[] prizeNumbers = new int[ticketNumbers.length];
          for (int i = 0; i < ticketNumbers.length; i++) {
            prizeNumbers[i] = prizes.contains(ticketNumbers[i]) ? 1 : 0;
          }
          return new VisualisationRedisService.TicketRedisData(
              barCode,
              new int[0],
              ticketNumbers,
              prizeNumbers
          );
        })
        .toList();
  }

  private List<Map<String, Object>> buildCombinations(BonusGameBuy gameBuy) {
    List<Map<String, Object>> result = new ArrayList<>();
    if (gameBuy.getGameData() == null || gameBuy.getGameData().getCoupons() == null) {
      return result;
    }
    for (var coupon : gameBuy.getGameData().getCoupons()) {
      Map<String, Object> entry = new LinkedHashMap<>();
      entry.put("barCode", coupon.getBarcode().toString());
      entry.put("numbers", coupon.getCombination());
      result.add(entry);
    }
    return result;
  }

  private Mono<List<Map<String, Object>>> generateCellRewards(BonusGameBuy gameBuy, List<Long> allRewardRuleIds) {
    if (gameBuy.getGameData() == null || gameBuy.getGameData().getCoupons() == null || allRewardRuleIds.isEmpty()) {
      return Mono.just(List.of());
    }
    return Flux.fromIterable(gameBuy.getGameData().getCoupons())
        .flatMap(coupon -> generateCellRewardsForCoupon(coupon, allRewardRuleIds))
        .collectList();
  }

  private Map<Integer, int[]> applyRealPrizeBars(List<Map<String, Object>> cellRewardsList,
                                                 BonusGameBuy gameBuy,
                                                 List<RefreshBeanConfiguration.BingoStepProgressBarBean.RuslottoPrize> levels,
                                                 List<Long> allRewardRuleIds,
                                                 int barcodeCount) {
    Map<Integer, int[]> initialStateByLevel = new HashMap<>();
    if (cellRewardsList.isEmpty() || allRewardRuleIds.isEmpty() || barcodeCount == 0) {
      return initialStateByLevel;
    }
    for (var level : levels) {
      if (level.level() == null || level.level() == 1 || level.targetCount() == null) {
        continue;
      }
      var moveId = level.rewardRuleIdMove();
      var moveIdInRules = allRewardRuleIds.stream()
          .anyMatch(id -> id != null && id.longValue() == moveId.longValue());
      if (!moveIdInRules) {
        continue;
      }
      int progressBarShift = allRewardRuleIds.size() * barcodeCount;
      int closes = progressBarShift / level.targetCount();
      int remainder = progressBarShift % level.targetCount();
      var prizeRuleId = level.rewardRuleIdPrize();
      if (prizeRuleId != null && closes > 0) {
        addRealPrizeCells(cellRewardsList, gameBuy, closes, prizeRuleId.longValue());
      }
      initialStateByLevel.put(level.level(), new int[]{remainder, closes});
    }
    return initialStateByLevel;
  }

  private void addRealPrizeCells(List<Map<String, Object>> cellRewardsList,
                                 BonusGameBuy gameBuy,
                                 int count,
                                 long prizeRuleId) {
    if (count <= 0) {
      return;
    }
   var barcodeToCombination = gameBuy.getGameData().getCoupons().stream()
        .collect(Collectors.toMap(
            c -> c.getBarcode().toString(),
            BonusGameBuyCoupon::getCombination,
            (a, b) -> a));
    for (int i = 0; i < count; i++) {
      List<Map<String, Object>> freeCells = new ArrayList<>();
      for (var coupon : cellRewardsList) {
        var barCode = (String) coupon.get("barCode");
        var allNums = barcodeToCombination.getOrDefault(barCode, List.of());
        var cells = (List<Map<String, Object>>) coupon.get("cells");
        Set<Integer> occupiedCells = cells == null ? Set.of() : cells.stream()
            .map(c -> (Integer) c.get("number"))
            .collect(Collectors.toSet());
        if (allNums.stream().anyMatch(n -> !occupiedCells.contains(n))) {
          freeCells.add(coupon);
        }
      }
      if (freeCells.isEmpty()) {
        log.warn("No free numbers to place REAL_PRIZE cell (count left={})", count - i);
        return;
      }
      var chosenCoupon = freeCells.get(random.nextInt(freeCells.size()));
      var barCode = (String) chosenCoupon.get("barCode");
      var allNums = barcodeToCombination.get(barCode);
      var cells = (List<Map<String, Object>>) chosenCoupon.get("cells");
      Set<Integer> occupied = cells.stream()
          .map(c -> (Integer) c.get("number"))
          .collect(Collectors.toSet());
      var free = allNums.stream().filter(n -> !occupied.contains(n)).toList();
      var chosenNumber = free.get(random.nextInt(free.size()));
      Map<String, Object> newCell = new LinkedHashMap<>();
      newCell.put("number", chosenNumber);
      newCell.put("reward_rule_id", prizeRuleId);
      newCell.put("reward_source", "REAL_PRIZE");
      newCell.put("is_collected", false);
      cells.add(newCell);
    }
  }

  private Mono<Map<String, Object>> generateCellRewardsForCoupon(BonusGameBuyCoupon coupon,
                                                                 List<Long> rewardRuleIds) {
    var combination = coupon.getCombination();
    var barCode = coupon.getBarcode().toString();
    int prizeCount = rewardRuleIds.size();
    if (prizeCount == 0 || combination.isEmpty()) {
      Map<String, Object> result = new LinkedHashMap<>();
      result.put("barCode", barCode);
      result.put("cells", List.of());
      return Mono.just(result);
    }
    var shuffled = new ArrayList<>(combination);
    Collections.shuffle(shuffled, random);
    var selectedNumbers = shuffled.subList(0, Math.min(prizeCount, shuffled.size()));
    return Flux.fromIterable(selectedNumbers)
        .flatMap(number -> {
          var rewardRuleId = rewardRuleIds.get(random.nextInt(rewardRuleIds.size()));
          return rewardService.getRandomRewardByRandomId(rewardRuleId)
              .flatMap(reward -> {
                if (reward.getType().equals(PrizeType.EMPTY)) {
                  return Mono.empty();
                }
                Map<String, Object> cell = new LinkedHashMap<>();
                cell.put("number", number);
                cell.put("reward_rule_id", rewardRuleId);
                cell.put("reward_source", "START");
                cell.put("is_collected", false);
                return Mono.just(cell);
              });
        })
        .collectList()
        .map(cells -> {
          Map<String, Object> result = new LinkedHashMap<>();
          result.put("barCode", barCode);
          result.put("cells", cells);
          return result;
        });
  }

  private BonusGameBuyStatus buildBuyStatusWithLastSession(UUID sessionUUID,
                                                           VisualisationUserGameEntity session,
                                                           List<String> barcodes,
                                                           Integer step,
                                                           Integer number,
                                                           List<LotteryDrawInfo> drawInfo,
                                                           Long drawId,
                                                           boolean redisExists) {
    var lastSessionBuilder = LastSession.builder()
        .sessionUUID(sessionUUID);
    if (redisExists) {
      lastSessionBuilder
          .modeNumber(1)
          .price(0)
          .step(step > 0 ? step : null)
          .number(number > 0 ? number : null)
          .barcodes(barcodes)
          .drawInfo(drawInfo)
          .drawNumber(!Objects.equals(session.getDrawId(), drawId) ? session.getDrawId() : null);
    } else {
      lastSessionBuilder
          .drawNumber(session.getDrawId() != null ? session.getDrawId() : null)
          .drawInfo(drawInfo);
    }
    return BonusGameBuyStatus.builder()
        .status(PurchaseStatus.SUCCESS)
        .sessionUUID(sessionUUID)
        .lastSession(lastSessionBuilder.build())
        .build();
  }

  private List<String> extractBarcodes(VisualisationUserGameEntity vizSession) {
    List<CouponCombination> combinations;
    try {
      combinations = JsonMapper.MAPPER.readValue(
          vizSession.getCombinations(), new TypeReference<>() {
          });
    } catch (Exception e) {
      log.error("Failed to extract barcodes: {}", e.getMessage());
      return List.of();
    }
    return combinations.stream()
        .map(CouponCombination::getBarCode)
        .toList();
  }

  private Mono<List<LotteryDrawInfo>> buildDrawInfo(VisualisationUserGameEntity session) {
    return visualisationRedisService.getDrawNumbers(session.getGameType(), session.getDrawId())
        .map(winNumbers -> {
          var drawInfo = new LotteryDrawInfo();
          drawInfo.setPlayed(winNumbers);
          return List.of(drawInfo);
        })
        .defaultIfEmpty(List.of());
  }

  private int currentDayOfWeek() {
    return LocalDate.now().getDayOfWeek().getValue();
  }

  protected String validateGameBuy(BonusGameBuy gameBuy) {
    if (Objects.isNull(gameBuy.getGameType())) {
      return "game type required";
    }
    if (Objects.isNull(gameBuy.getGameData()) || Objects.isNull(gameBuy.getGameData().getDrawId())) {
      return "draw id required";
    }
    if (gameBuy.getGameData().getCoupons() == null || gameBuy.getGameData().getCoupons().isEmpty()) {
      return "coupons required";
    }
    var allHaveBarcodes = gameBuy.getGameData().getCoupons().stream().allMatch(c -> c.getBarcode() != null);
    if (!allHaveBarcodes) {
      return "barcode is required";
    }
    if (Objects.isNull(gameBuy.getUserId())) {
      return "user required";
    }
    return null;
  }

}
