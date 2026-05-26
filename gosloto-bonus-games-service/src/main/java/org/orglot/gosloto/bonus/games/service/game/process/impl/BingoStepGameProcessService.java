package org.orglot.gosloto.bonus.games.service.game.process.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import lombok.extern.slf4j.Slf4j;
import org.gosloto.bonus.accrual.GrpcGoslotoAccrualClient;
import org.gosloto.bonus.accrual.model.dto.RewardDto;
import org.gosloto.bonus.accrual.model.request.TransactionalDebitRequestDto;
import org.gosloto.bonus.accrual.model.responce.RewardResponseDto;
import org.orglot.bonus.games.model.BonusGameSpecType;
import org.orglot.bonus.games.model.request.BonusGameBuy;
import org.orglot.bonus.games.model.response.BonusGameBuyStatus;
import org.orglot.bonus.games.model.response.BonusGamePlayStatus;
import org.orglot.bonus.games.model.response.GameCompleteResult;
import org.orglot.bonus.games.model.response.PlayRewardData;
import org.orglot.bonus.games.model.response.PlayStatusResponse;
import org.orglot.bonus.games.model.response.PlayTicketData;
import org.orglot.bonus.games.model.response.PrizeType;
import org.orglot.bonus.games.model.response.ProgressBarData;
import org.orglot.bonus.games.model.response.Reward;
import org.orglot.gosloto.bonus.games.config.RefreshBeanConfiguration;
import org.orglot.gosloto.bonus.games.mapper.JsonMapper;
import org.orglot.gosloto.bonus.games.model.CellReward;
import org.orglot.gosloto.bonus.games.model.CouponCellRewards;
import org.orglot.gosloto.bonus.games.model.CouponCombination;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.orglot.gosloto.bonus.games.model.VisualisationUserGameEntity;
import org.orglot.gosloto.bonus.games.properties.AppProperties;
import org.orglot.gosloto.bonus.games.service.BonusGameSettingsService;
import org.orglot.gosloto.bonus.games.service.PaymentRulesService;
import org.orglot.gosloto.bonus.games.service.PrizeService;
import org.orglot.gosloto.bonus.games.service.RewardService;
import org.orglot.gosloto.bonus.games.service.UserSessionService;
import org.orglot.gosloto.bonus.games.service.VisualisationRedisService;
import org.orglot.gosloto.bonus.games.service.VisualisationUserGameService;
import org.orglot.gosloto.bonus.games.service.game.buy.BingoStepGameBuyService;
import org.orglot.gosloto.components.log.LogRepository;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
public class BingoStepGameProcessService extends AbstractBonusGameProcessHandler {

  private static final String REASON = "ZBONUS_SHOP";
  private static final String TERMINAL = "1035";
  private static final String ACTION_TYPE = "PAY";

  private final BonusGameSettingsService bonusGameSettingsService;
  private final LogRepository logRepository;
  private final RewardService rewardService;
  private final BingoStepGameBuyService buyService;
  private final VisualisationUserGameService visualisationUserGameService;
  private final VisualisationRedisService visualisationRedisService;
  private final PaymentRulesService paymentRulesService;
  private final Random random;
  private final RefreshBeanConfiguration.BingoStepProgressBarBean progressBarConfig;

  public BingoStepGameProcessService(UserSessionService userSessionService,
                                     BonusGameSettingsService bonusGameSettingsService,
                                     BingoStepGameBuyService bingoStepGameBuyService,
                                     LogRepository logRepository,
                                     RewardService rewardService,
                                     GrpcGoslotoAccrualClient accrualClient,
                                     PaymentRulesService paymentRulesService,
                                     AppProperties appProperties,
                                     VisualisationUserGameService visualisationUserGameService,
                                     VisualisationRedisService visualisationRedisService,
                                     RefreshBeanConfiguration.BingoStepProgressBarBean progressBarConfig) {
    super(userSessionService, bingoStepGameBuyService, accrualClient, paymentRulesService, appProperties, logRepository);
    this.bonusGameSettingsService = bonusGameSettingsService;
    this.rewardService = rewardService;
    this.logRepository = logRepository;
    this.buyService = bingoStepGameBuyService;
    this.visualisationUserGameService = visualisationUserGameService;
    this.visualisationRedisService = visualisationRedisService;
    this.paymentRulesService = paymentRulesService;
    this.random = new Random();
    this.progressBarConfig = progressBarConfig;
  }

  @Override
  protected BonusGameSettingsService getBonusGameSettingsService() {
    return bonusGameSettingsService;
  }

  @Override
  protected BonusGameSpecType getExpectedSpec() {
    return BonusGameSpecType.BINGO_STEP;
  }

  @Override
  public Mono<BonusGameBuyStatus> buyGame(BonusGameBuy gameBuy) {
    if (isIntervalGame(gameBuy.getGameType())) {
      return handleIntervalBuy(gameBuy, bonusGameSettingsService);
    }
    return super.buyGame(gameBuy);
  }

  @Override
  protected Mono<GameCompleteResult> doCompleteBonusGame(UserSession userSession,
                                                         Boolean isWin,
                                                         int score,
                                                         int avscore,
                                                         String mobile) {
    return Mono.error(new UnsupportedOperationException(
        "BingoStepGameProcessService does not support completeBonusGame"));
  }

  public Mono<BonusGamePlayStatus> playVisualization(VisualisationUserGameEntity session,
                                                     Integer step,
                                                     Integer number,
                                                     List<String> barcodes,
                                                     String mobile) {
    var sessionId = session.getSessionId();
    var userId = session.getUserId();
    var allBarcodes = extractBarcodes(session);
    return visualisationRedisService.refreshSessionTTL(sessionId, userId, allBarcodes)
        .then(Mono.defer(() -> {
          var updateStatus = "START".equals(session.getStatus()) ?
              visualisationUserGameService.updateStatus(session.getId(), "IN_PROGRESS") : Mono.empty();
          return updateStatus.then(Mono.defer(() -> {
            if (step == 0 && number == null) {
              return handleInitialization(sessionId, userId, session);
            }
            if (number == null) {
              return Mono.just(BonusGamePlayStatus.error("number.required"));
            }
            return handleNumberClick(sessionId, userId, session, step, number, barcodes, mobile);
          }));
        }))
        .onErrorResume(e -> {
          log.error("Error in playVisualization: {}", e.getMessage());
          return Mono.just(BonusGamePlayStatus.error(e.getMessage()));
        });
  }

  public Mono<GameCompleteResult> completeVisualization(VisualisationUserGameEntity vizSession,
                                                        Long userId,
                                                        String mobile) throws JsonProcessingException {
    var sessionId = vizSession.getSessionId();
    List<PlayRewardData> storedRewards;
    try {
      if (vizSession.getRewards() != null && !vizSession.getRewards().isEmpty()) {
        storedRewards = JsonMapper.MAPPER.readValue(vizSession.getRewards(), new TypeReference<>() {
            });
      } else {
        storedRewards = List.of();
      }
    } catch (Exception e) {
      log.error("Failed to parse rewards for complete: {}", e.getMessage());
      storedRewards = List.of();
    }
    int totalPrize = storedRewards.stream()
        .filter(r -> r.getValue() != null)
        .mapToInt(PlayRewardData::getValue)
        .sum();
    List<Reward> rewards = storedRewards.stream().map(this::toReward).toList();
    return visualisationUserGameService.updateStatus(vizSession.getId(), "SUCCESS")
        .then(visualisationRedisService.cleanupSession(sessionId, userId))
        .thenReturn(GameCompleteResult.builder()
            .status(PlayStatusResponse.SUCCESS)
            .rewards(rewards)
            .totalPrize(totalPrize)
            .consumables(List.of())
            .build())
        .onErrorResume(error -> {
          log.error("Error when completeVisualization: {}", error.getMessage());
          return Mono.just(GameCompleteResult.builder()
              .status(PlayStatusResponse.ERROR)
              .error("complete.with.error")
              .totalPrize(0)
              .consumables(List.of())
              .build());
        });
  }

  private Mono<RewardResponseDto> executeDebit(String mobile, String gameType, String sessionId, Long userId, List<Integer> ruleIds) {
    if (!ruleIds.isEmpty()) {
      Map<String, String> details = new HashMap<>();
      details.put("mobile", mobile != null ? mobile : "");
      details.put("reason", REASON);
      details.put("description", "Win " + gameType);
      details.put("productCode", appProperties.getProductCode());
      details.put("terminal", TERMINAL);
      details.put("action", ACTION_TYPE);
      details.put("game_type", gameType);
      details.put("game_mnemonic", gameType);
      details.put("payment_kind", "BONUS_WALLET");
      details.put("payment_id", "BONUS_WALLET");
      var request = TransactionalDebitRequestDto.builder()
          .transactionId(UUID.randomUUID().toString())
          .transactionPath("bonus-games")
          .transactionDetails(details)
          .userId(userId)
          .createIfNotExists(true)
          .rewardRuleIds(ruleIds)
          .build();
      return accrualClient.transactionalOperations().debit(request)
          .flatMap(resp -> {
            if (resp.getError() != null) {
              return Mono.error(new RuntimeException("Debit failed: " + resp.getError().getMessage()));
            }
            return Mono.just(resp);
          });
    } else {
      return Mono.just(new RewardResponseDto());
    }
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

  private Mono<BonusGamePlayStatus> handleInitialization(String sessionId, Long userId,
                                                         VisualisationUserGameEntity vizSession) {
    var prizeNumbersByBarcode = extractPrizeNumbers(vizSession);
    return visualisationRedisService.getAllProgressBars(sessionId)
        .flatMap(progressBarLevels ->
            visualisationRedisService.getSessionTickets(sessionId, userId)
                .collectList()
                .map(tickets -> {
                  var progressBarsResponse = progressBarLevels.stream()
                      .map(lvl -> ProgressBarData.builder()
                          .level(lvl.level())
                          .targetCount(lvl.targetCount())
                          .filledSteps(lvl.filled())
                          .closeCount(lvl.closeCount())
                          .build())
                      .toList();
                  return BonusGamePlayStatus.builder()
                      .status(PlayStatusResponse.IN_PROGRESS)
                      .progressBars(progressBarsResponse)
                      .tickets(tickets.stream()
                          .map(t -> PlayTicketData.builder()
                              .barCode(t.barCode())
                              .prizeNumbers(prizeNumbersByBarcode.getOrDefault(t.barCode(), List.of()))
                              .build())
                          .toList())
                      .prizes(PrizeService.LOSE_PRIZE)
                      .build();
                })
        );
  }

  private Mono<BonusGamePlayStatus> handleNumberClick(String sessionId,
                                                      Long userId,
                                                      VisualisationUserGameEntity vizSession,
                                                      Integer step,
                                                      Integer number,
                                                      List<String> barcodes,
                                                      String mobile) {
    var gameType = vizSession.getGameType();
    var drawId = vizSession.getDrawId();
    return visualisationRedisService.getDrawPosition(gameType, drawId, number)
        .flatMap(drawPosition -> {
          if (drawPosition < 0 || !step.equals(drawPosition)) {
            log.warn("Fraud: step {} != drawPosition {} for number {}", step, drawPosition, number);
            return resetSessionOnFraud(vizSession, userId);
          }
          return visualisationRedisService.isNumberInDraw(gameType, drawId, number)
              .flatMap(isInDraw -> {
                if (!isInDraw) {
                  log.warn("Fraud: number {} not in draw", number);
                  return resetSessionOnFraud(vizSession, userId);
                }
                boolean inCombinations = validateNumberInCombinations(vizSession, number, barcodes);
                if (!inCombinations) {
                  log.warn("Fraud: number {} not in ticket combinations", number);
                  return resetSessionOnFraud(vizSession, userId);
                }
                return setNumberBitsInRedis(sessionId, userId, number, barcodes, vizSession)
                    .flatMap(fraudDetected -> {
                      if (fraudDetected) {
                        log.warn("Fraud: bit already 1 for number {}", number);
                        return resetSessionOnFraud(vizSession, userId);
                      }
                      return visualisationRedisService.setDrawStep(sessionId, vizSession.getDrawId(), step, number)
                          .then(processProgressAndPrizes(sessionId, userId, vizSession, number, barcodes, mobile));
                    });
              });
        });
  }

  private Mono<BonusGamePlayStatus> processProgressAndPrizes(String sessionId,
                                                             Long userId,
                                                             VisualisationUserGameEntity vizSession,
                                                             Integer number,
                                                             List<String> barcodes,
                                                             String mobile) {
    return Mono.zip(
        visualisationRedisService.getAllProgressBars(sessionId),
        visualisationRedisService.getSessionTickets(sessionId, userId).collectList()
    ).flatMap(tuple -> {
      var progressBarLevels = tuple.getT1();
      var allTickets = tuple.getT2();
      var totalMarkedWithoutPrize = countMarked(allTickets, false);
      var totalMarkedWithPrize = countMarked(allTickets, true);
      return processAllProgressBarLevels(sessionId, userId, vizSession, barcodes,
          allTickets, progressBarLevels, totalMarkedWithoutPrize, totalMarkedWithPrize, mobile)
          .flatMap(progressResult -> {
            Mono<CellPrizeResult> cellPrize = checkCellPrize(sessionId, vizSession, number, barcodes, mobile);
            return cellPrize.defaultIfEmpty(new CellPrizeResult(List.of()))
                .map(cellResult -> {
                  var prizeNumbersByBarcode = extractPrizeNumbers(vizSession);
                  var ticketDataList = barcodes.stream()
                      .map(barCode -> PlayTicketData.builder()
                          .barCode(barCode)
                          .prizeNumbers(prizeNumbersByBarcode.getOrDefault(barCode, List.of()))
                          .build())
                      .toList();
                  List<PlayRewardData> allRewards = new ArrayList<>(progressResult.realPrizeRewards());
                  allRewards.addAll(cellResult.rewards());
                  var progressBarsResponse = progressResult.levels().stream()
                      .map(lvl -> ProgressBarData.builder()
                          .level(lvl.level())
                          .targetCount(lvl.targetCount())
                          .filledSteps(lvl.filledSteps())
                          .closeCount(lvl.closeCount())
                          .build())
                      .toList();
                  return BonusGamePlayStatus.builder()
                      .status(PlayStatusResponse.IN_PROGRESS)
                      .tickets(ticketDataList)
                      .rewards(allRewards.isEmpty() ? null : allRewards)
                      .progressBars(progressBarsResponse)
                      .prizes(PrizeService.LOSE_PRIZE)
                      .build();
                });
          });
    });
  }

  private int countMarked(List<VisualisationRedisService.TicketRedisData> tickets, boolean withPrize) {
    int target = withPrize ? 1 : 0;
    return tickets.stream()
        .mapToInt(t -> {
          int count = 0;
          var selected = t.selectedNumbers();
          var prizes = t.prizeNumbers();
          for (int i = 0; i < selected.length; i++) {
            if (selected[i] == 1 && prizes[i] == target) {
              count++;
            }
          }
          return count;
        }).sum();
  }

  private Mono<ProgressBarLevelsResult> processAllProgressBarLevels(String sessionId, Long userId,
                                                                    VisualisationUserGameEntity vizSession, List<String> barcodes,
                                                                    List<VisualisationRedisService.TicketRedisData> allTickets,
                                                                    List<VisualisationRedisService.ProgressBarState> progressBarLevels,
                                                                    int totalMarkedWithoutPrize,
                                                                    int totalMarkedWithPrize,
                                                                    String mobile) {
    return Flux.fromIterable(progressBarLevels)
        .concatMap(level -> {
          if (level.level() == 1) {
            return processBaseLevel(sessionId, userId, vizSession, barcodes, allTickets,
                level, totalMarkedWithoutPrize)
                .map(lvl -> new LevelStep(lvl, List.of()));
          }
          return processRealLevel(sessionId, vizSession, level, totalMarkedWithPrize, mobile);
        })
        .collectList()
        .map(steps -> {
          List<ProgressBarLevel> levels = new ArrayList<>(steps.size());
          List<PlayRewardData> rewards = new ArrayList<>();
          for (var step : steps) {
            levels.add(step.level());
            rewards.addAll(step.rewards());
          }
          return new ProgressBarLevelsResult(levels, rewards);
        });
  }

  private Mono<LevelStep> processRealLevel(String sessionId,
                                           VisualisationUserGameEntity vizSession,
                                           VisualisationRedisService.ProgressBarState level,
                                           int totalMarkedWithPrize,
                                           String mobile) {
    var targetCount = level.targetCount();
    var closeCount = level.closeCount();
    if (closeCount >= 1) {
      return Mono.just(new LevelStep(
          new ProgressBarLevel(level.level(), targetCount, targetCount, closeCount), List.of()));
    }
    var barClosed = targetCount > 0 && totalMarkedWithPrize >= targetCount;
    var filledSteps = barClosed ? targetCount : totalMarkedWithPrize;
    var newCloseCount = barClosed ? closeCount + 1 : closeCount;
    if (barClosed) {
      return visualisationRedisService.setClosedTotalAndIncrementCloseCount(
              sessionId, level.level(), totalMarkedWithPrize)
          .then(awardRealPrizes(sessionId, vizSession, level, mobile))
          .map(rewards -> new LevelStep(
              new ProgressBarLevel(level.level(), targetCount, filledSteps, newCloseCount), rewards));
    }
    return Mono.just(new LevelStep(
        new ProgressBarLevel(level.level(), targetCount, filledSteps, newCloseCount), List.of()));
  }

  private Mono<List<PlayRewardData>> awardRealPrizes(String sessionId,
                                                     VisualisationUserGameEntity vizSession,
                                                     VisualisationRedisService.ProgressBarState level,
                                                     String mobile) {
    var prizeRuleId = level.rewardRuleIdPrize();
    if (prizeRuleId == null) {
      return Mono.just(List.of());
    }
    var multiplayer = Math.max(level.multiplayer(), 1);
    return Flux.range(0, multiplayer)
        .concatMap(i -> rewardService.getRandomRewardByRandomId(prizeRuleId.longValue())
            .flatMap(reward -> {
              if (reward.getType().equals(PrizeType.EMPTY)) {
                return Mono.empty();
              }
              var playReward = toPlayReward(reward);
              return executeDebit(mobile, vizSession.getGameType(), sessionId,
                  vizSession.getUserId(), List.of(prizeRuleId))
                  .then(appendToRewards(vizSession, playReward))
                  .thenReturn(playReward);
            }))
        .collectList();
  }

  private Mono<ProgressBarLevel> processBaseLevel(String sessionId, Long userId,
                                                  VisualisationUserGameEntity vizSession,
                                                  List<String> barcodes,
                                                  List<VisualisationRedisService.TicketRedisData> allTickets,
                                                  VisualisationRedisService.ProgressBarState level,
                                                  int totalMarkedWithoutPrize) {
    var targetCount = level.targetCount();
    var closedTotal = level.closedTotal();
    var closeCount = level.closeCount();
    var progress = totalMarkedWithoutPrize - closedTotal;
    var barClosed = targetCount > 0 && progress >= targetCount;
    var filledSteps = barClosed ? targetCount : progress;
    var newCloseCount = barClosed ? closeCount + 1 : closeCount;
    if (barClosed) {
      return visualisationRedisService.setClosedTotalAndIncrementCloseCount(
              sessionId, level.level(), totalMarkedWithoutPrize)
          .then(handleProgressBarClosed(sessionId, userId, vizSession, barcodes, allTickets, level))
          .thenReturn(new ProgressBarLevel(level.level(), targetCount, filledSteps, newCloseCount));
    }
    return Mono.just(new ProgressBarLevel(level.level(), targetCount, filledSteps, newCloseCount));
  }

  private Mono<Void> handleProgressBarClosed(String sessionId, Long userId, VisualisationUserGameEntity vizSession,
                                             List<String> barcodes,
                                             List<VisualisationRedisService.TicketRedisData> allTickets,
                                             VisualisationRedisService.ProgressBarState level) {
    var moveRuleId = level.rewardRuleIdMove();
    if (moveRuleId == null) {
      return Mono.empty();
    }
    var matchingTickets = allTickets.stream()
        .filter(t -> barcodes.contains(t.barCode()))
        .toList();
    if (matchingTickets.isEmpty()) {
      return Mono.empty();
    }
    var chosenTicket = matchingTickets.get(random.nextInt(matchingTickets.size()));
    List<FreeNumber> freeNumbers = new ArrayList<>();
    int[] ticketNums = chosenTicket.ticketNumbers();
    int[] selected = chosenTicket.selectedNumbers();
    int[] prizes = chosenTicket.prizeNumbers();
    for (int i = 0; i < ticketNums.length; i++) {
      if (selected[i] == 0 && prizes[i] == 0) {
        freeNumbers.add(new FreeNumber(chosenTicket.barCode(), ticketNums[i], i));
      }
    }
    if (freeNumbers.isEmpty()) {
      return Mono.empty();
    }
    var chosenNumber = freeNumbers.get(random.nextInt(freeNumbers.size()));
    return rewardService.getRandomRewardByRandomId(moveRuleId.longValue())
        .flatMap(reward -> {
          if (reward.getType().equals(PrizeType.EMPTY)) {
            return Mono.empty();
          }
          return addCellReward(vizSession, chosenNumber.barCode(),
              chosenNumber.number(), moveRuleId.longValue(), "PROGRESS_BAR")
              .then(visualisationRedisService.setPrizeNumberBit(
                  sessionId, userId, chosenNumber.barCode(), chosenNumber.index()));
        })
        .then();
  }

  private Mono<CellPrizeResult> checkCellPrize(String sessionId,
                                               VisualisationUserGameEntity visualisationUserGame,
                                               Integer number,
                                               List<String> barcodes,
                                               String mobile) {
    List<CouponCellRewards> cellRewardsList;
    try {
      cellRewardsList = JsonMapper.MAPPER.readValue(
          visualisationUserGame.getCellRewards(), new TypeReference<>() {
          });
    } catch (Exception e) {
      log.error("Failed to parse cell rewards: {}", e.getMessage());
      return Mono.just(new CellPrizeResult(List.of()));
    }
    List<CellMatch> matches = new ArrayList<>();
    for (var barCode : barcodes) {
      var foundCell = findCellReward(cellRewardsList, barCode, number);
      if (foundCell != null) {
        matches.add(new CellMatch(barCode, foundCell));
      }
    }
    if (matches.isEmpty()) {
      return Mono.just(new CellPrizeResult(List.of()));
    }
    return Flux.fromIterable(matches)
        .concatMap(match -> processCellPrize(sessionId, visualisationUserGame, match, mobile))
        .collectList()
        .flatMap(results -> saveCellRewards(visualisationUserGame, results));

  }

  private Mono<CellProcessResult> processCellPrize(String sessionId,
                                                VisualisationUserGameEntity visualisationUserGame,
                                                CellMatch match,
                                                String mobile) {
    var cell = match.cell();
    var rewardRuleId = cell.getRewardRuleId();
    return markCellRewardCollected(visualisationUserGame, match.barCode(), cell.getNumber())
        .then(rewardService.getRandomRewardByRandomId(rewardRuleId))
        .flatMap(reward -> {
          if (reward.getType().equals(PrizeType.EMPTY)) {
            return Mono.just(new CellProcessResult(match, List.of()));
          }
          var debitRuleId = reward.getId() != null ? reward.getId().intValue() : rewardRuleId.intValue();
          return executeDebit(mobile, visualisationUserGame.getGameType(), sessionId,
                  visualisationUserGame.getUserId(), List.of(debitRuleId))
              .map(debitResponse -> new CellProcessResult(match, toPlayRewards(debitResponse)));
        });
  }

  private Mono<CellPrizeResult> saveCellRewards(VisualisationUserGameEntity vizSession,
                                                List<CellProcessResult> results) {
    if (results.isEmpty()) {
      return Mono.just(new CellPrizeResult(List.of()));
    }
    var rewards = results.stream()
        .flatMap(r -> r.rewards().stream())
        .toList();
    String updatedCellsJson;
    String updatedRewardsJson;
    try {
      List<CouponCellRewards> cellRewardsList = JsonMapper.MAPPER.readValue(
          vizSession.getCellRewards(), new TypeReference<>() {
          });
      for (var result : results) {
        var match = result.match();
        for (var coupon : cellRewardsList) {
          if (!match.barCode().equals(coupon.getBarCode()) || coupon.getCells() == null) {
            continue;
          }
          for (var cell : coupon.getCells()) {
            if (match.cell().getNumber().equals(cell.getNumber()) && Boolean.FALSE.equals(cell.getIsCollected())) {
              cell.setIsCollected(true);
              break;
            }
          }
          break;
        }
      }
      updatedCellsJson = JsonMapper.MAPPER.writeValueAsString(cellRewardsList);
      vizSession.setCellRewards(updatedCellsJson);
      List<PlayRewardData> rewardsList;
      if (vizSession.getRewards() != null && !vizSession.getRewards().isEmpty()) {
        rewardsList = new ArrayList<>(JsonMapper.MAPPER.readValue(vizSession.getRewards(), new TypeReference<List<PlayRewardData>>() {
            }));
      } else {
        rewardsList = new ArrayList<>();
      }
      rewardsList.addAll(rewards);
      updatedRewardsJson = JsonMapper.MAPPER.writeValueAsString(rewardsList);
      vizSession.setRewards(updatedRewardsJson);
    } catch (Exception e) {
      return Mono.error(new RuntimeException("Failed processing cell matches", e));
    }
    var resultRewards = rewards.isEmpty() ? Mono.empty() :
        visualisationUserGameService.updateRewards(vizSession.getSessionId(), updatedRewardsJson);
    return visualisationUserGameService.updateCellRewards(vizSession.getSessionId(), updatedCellsJson)
        .then(resultRewards)
        .thenReturn(new CellPrizeResult(rewards));
  }

  private CellReward findCellReward(List<CouponCellRewards> cellRewardsList,
                                    String barCode, Integer number) {
    for (var coupon : cellRewardsList) {
      if (!barCode.equals(coupon.getBarCode())) {
        continue;
      }
      if (coupon.getCells() == null) {
        continue;
      }
      return coupon.getCells().stream()
          .filter(c -> number.equals(c.getNumber()) && Boolean.FALSE.equals(c.getIsCollected()))
          .findFirst()
          .orElse(null);
    }
    return null;
  }

  private boolean validateNumberInCombinations(VisualisationUserGameEntity visualisationUserGame,
                                               Integer number,
                                               List<String> barcodes) {
    List<CouponCombination> combinations;
    try {
      combinations = JsonMapper.MAPPER.readValue(
          visualisationUserGame.getCombinations(), new TypeReference<>() {
          });
    } catch (Exception e) {
      log.error("Failed to parse combinations: {}", e.getMessage());
      return false;
    }
    return combinations.stream()
        .filter(c -> barcodes.contains(c.getBarCode()))
        .anyMatch(c -> c.getNumbers() != null && c.getNumbers().contains(number));
  }

  private Mono<Boolean> setNumberBitsInRedis(String sessionId,
                                             Long userId,
                                             Integer number,
                                             List<String> barcodes,
                                             VisualisationUserGameEntity visualisationUserGame) {
    List<CouponCombination> combinations;
    try {
      combinations = JsonMapper.MAPPER.readValue(
          visualisationUserGame.getCombinations(), new TypeReference<>() {
          });
    } catch (Exception e) {
      log.error("Failed to parse combinations for redis write: {}", e.getMessage());
      return Mono.just(true);
    }
    List<Mono<Boolean>> operations = new ArrayList<>();
    for (var combo : combinations) {
      if (!barcodes.contains(combo.getBarCode())) {
        continue;
      }
      if (combo.getNumbers() == null || !combo.getNumbers().contains(number)) {
        continue;
      }
      int index = combo.getNumbers().indexOf(number);
      operations.add(visualisationRedisService.setSelectedNumberBit(
          sessionId, userId, combo.getBarCode(), index));
    }
    if (operations.isEmpty()) {
      return Mono.just(true);
    }
    return Flux.merge(operations)
        .filter(alreadySet -> alreadySet)
        .hasElements();

  }

  private Mono<BonusGamePlayStatus> resetSessionOnFraud(VisualisationUserGameEntity vizSession,
                                                        Long userId) {
    var sessionId = vizSession.getSessionId();
    return visualisationUserGameService.updateStatus(vizSession.getId(), "SUCCESS")
        .then(visualisationRedisService.cleanupSession(sessionId, userId))
        .thenReturn(BonusGamePlayStatus.builder()
            .status(PlayStatusResponse.ERROR)
            .error("fraud.detected")
            .prizes(PrizeService.LOSE_PRIZE)
            .build());
  }

  private Mono<Void> addCellReward(VisualisationUserGameEntity vizSession,
                                   String barCode, Integer number,
                                   Long rewardRuleId, String rewardSource) {
    try {
      List<CouponCellRewards> cellRewardsList = JsonMapper.MAPPER.readValue(
          vizSession.getCellRewards(), new TypeReference<>() {
          });
      for (var coupon : cellRewardsList) {
        if (barCode.equals(coupon.getBarCode())) {
          var newCell = new CellReward(number, rewardRuleId, rewardSource, false);
          coupon.getCells().add(newCell);
          break;
        }
      }
      String updatedJson = JsonMapper.MAPPER.writeValueAsString(cellRewardsList);
      vizSession.setCellRewards(updatedJson);
      return visualisationUserGameService.updateCellRewards(vizSession.getSessionId(), updatedJson);
    } catch (Exception e) {
      return Mono.error(new RuntimeException("Failed to add cell reward", e));
    }
  }

  private Map<String, List<Integer>> extractPrizeNumbers(VisualisationUserGameEntity vizSession) {
    List<CouponCellRewards> cellRewardsList;
    try {
      cellRewardsList = JsonMapper.MAPPER.readValue(
          vizSession.getCellRewards(), new TypeReference<>() {
          });
    } catch (Exception e) {
      log.error("Failed to extract prize numbers: {}", e.getMessage());
      return Map.of();
    }
    return cellRewardsList.stream()
        .collect(Collectors.toMap(
            CouponCellRewards::getBarCode,
            coupon -> coupon.getCells() != null ? coupon.getCells().stream()
                .map(CellReward::getNumber)
                .toList() : List.of()
        ));
  }

  private Mono<Void> markCellRewardCollected(VisualisationUserGameEntity vizSession,
                                             String barCode, Integer number) {
    List<CouponCellRewards> cellRewardsList;
    String updatedJson;
    try {
      cellRewardsList = JsonMapper.MAPPER.readValue(
          vizSession.getCellRewards(), new TypeReference<>() {
          });
      for (var coupon : cellRewardsList) {
        if (barCode.equals(coupon.getBarCode())) {
          if (coupon.getCells() == null) break;
          for (var cell : coupon.getCells()) {
            if (number.equals(cell.getNumber()) && Boolean.FALSE.equals(cell.getIsCollected())) {
              cell.setIsCollected(true);
              break;
            }
          }
          break;
        }
      }
      updatedJson = JsonMapper.MAPPER.writeValueAsString(cellRewardsList);
      vizSession.setCellRewards(updatedJson);
    } catch (Exception e) {
      return Mono.error(new RuntimeException("Failed to mark collected", e));
    }
    return visualisationUserGameService.updateCellRewards(vizSession.getSessionId(), updatedJson);
  }

  private Mono<Void> appendToRewards(VisualisationUserGameEntity vizSession,
                                     PlayRewardData reward) {
    List<PlayRewardData> rewardsList;
    try {
      if (vizSession.getRewards() != null && !vizSession.getRewards().isEmpty()) {
        rewardsList = new ArrayList<>(JsonMapper.MAPPER.readValue(vizSession.getRewards(),
            new TypeReference<List<PlayRewardData>>() {
            }));
      } else {
        rewardsList = new ArrayList<>();
      }
      rewardsList.add(reward);
      var updatedJson = JsonMapper.MAPPER.writeValueAsString(rewardsList);
      vizSession.setRewards(updatedJson);
    } catch (Exception e) {
      return Mono.error(new RuntimeException("Failed to append reward", e));
    }
    return visualisationUserGameService.updateRewards(vizSession.getSessionId(), vizSession.getRewards());
  }

  private List<PlayRewardData> toPlayRewards(RewardResponseDto response) {
    if (response == null || response.getRewards() == null) {
      return List.of();
    }
    return response.getRewards().stream()
        .map(this::toPlayReward)
        .toList();
  }

  private PlayRewardData toPlayReward(RewardDto r) {
    return PlayRewardData.builder()
        .id(r.getObjectId() == null ? null : Long.valueOf(r.getObjectId()))
        .url(r.getImageBasic())
        .iconUrl(r.getImageIcon())
        .value(Math.toIntExact(r.getCount()))
        .prizeSubType(r.getSubType())
        .type(PrizeType.valueOf(r.getType()))
        .description(r.getDescription())
        .name(r.getName())
        .build();
  }

  private PlayRewardData toPlayReward(Reward reward) {
    return PlayRewardData.builder()
        .id(reward.getId())
        .url(reward.getUrl())
        .iconUrl(reward.getUrl())
        .value(reward.getValue().intValue())
        .prizeSubType(reward.getPrizeSubType())
        .type(reward.getType())
        .description(reward.getDescription())
        .name(reward.getName())
        .build();
  }

  private Reward toReward(PlayRewardData playReward) {
    return Reward.builder()
        .id(playReward.getId())
        .url(playReward.getUrl())
        .value(playReward.getValue().longValue())
        .type(playReward.getType())
        .prizeSubType(playReward.getPrizeSubType())
        .description(playReward.getDescription())
        .name(playReward.getName())
        .build();
  }

  private record FreeNumber(String barCode, int number, int index) {
  }

  private record CellPrizeResult(List<PlayRewardData> rewards) {
  }

  private record ProgressBarLevel(int level, int targetCount, int filledSteps, int closeCount) {
  }

  private record LevelStep(ProgressBarLevel level, List<PlayRewardData> rewards) {
  }

  private record ProgressBarLevelsResult(List<ProgressBarLevel> levels, List<PlayRewardData> realPrizeRewards) {
  }

  private record CellMatch(String barCode, CellReward cell) {
  }

  private record CellProcessResult(CellMatch match, List<PlayRewardData> rewards) {
  }
}
