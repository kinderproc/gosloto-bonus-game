package org.orglot.gosloto.bonus.games.service.game.process.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import lombok.extern.slf4j.Slf4j;
import org.gosloto.bonus.accrual.GrpcGoslotoAccrualClient;
import org.gosloto.bonus.accrual.model.request.TransactionalDebitRequestDto;
import org.gosloto.bonus.accrual.model.responce.RewardResponseDto;
import org.orglot.bonus.games.model.BonusGameSpecType;
import org.orglot.bonus.games.model.BonusGameType;
import org.orglot.bonus.games.model.PrizeSubType;
import org.orglot.bonus.games.model.request.BonusGameBuy;
import org.orglot.bonus.games.model.response.BonusGameBuyStatus;
import org.orglot.bonus.games.model.response.BonusGamePlayStatus;
import org.orglot.bonus.games.model.response.GameCompleteResult;
import org.orglot.bonus.games.model.response.PlayRewardData;
import org.orglot.bonus.games.model.response.PlayStatusResponse;
import org.orglot.bonus.games.model.response.PlayTicketData;
import org.orglot.bonus.games.model.response.PrizeType;
import org.orglot.bonus.games.model.response.Reward;
import org.orglot.gosloto.bonus.games.mapper.JsonMapper;
import org.orglot.gosloto.bonus.games.model.CellReward;
import org.orglot.gosloto.bonus.games.model.CouponCellRewards;
import org.orglot.gosloto.bonus.games.model.CouponCombination;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.orglot.gosloto.bonus.games.model.VisualisationUserGameEntity;
import org.orglot.gosloto.bonus.games.properties.AppProperties;
import org.orglot.gosloto.bonus.games.service.BonusGameSettingsService;
import org.orglot.gosloto.bonus.games.service.PaymentRulesService;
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
import java.util.stream.Collectors;
import java.util.stream.Stream;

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

  public BingoStepGameProcessService(UserSessionService userSessionService,
                                     BonusGameSettingsService bonusGameSettingsService,
                                     BingoStepGameBuyService bingoStepGameBuyService,
                                     LogRepository logRepository,

                                     GrpcGoslotoAccrualClient accrualClient,
                                     PaymentRulesService paymentRulesService,
                                     AppProperties appProperties,
                                     VisualisationUserGameService visualisationUserGameService,
                                     VisualisationRedisService visualisationRedisService) {
    super(userSessionService, bingoStepGameBuyService, accrualClient, paymentRulesService, appProperties, logRepository);
    this.bonusGameSettingsService = bonusGameSettingsService;
    this.rewardService = rewardService;
    this.logRepository = logRepository;
    this.buyService = bingoStepGameBuyService;
    this.visualisationUserGameService = visualisationUserGameService;
    this.visualisationRedisService = visualisationRedisService;
    this.paymentRulesService = paymentRulesService;
    this.random = new Random();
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
                                                     List<String> barcodes) {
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
            return handleNumberClick(sessionId, userId, session, step, number, barcodes);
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
    var gameType = vizSession.getGameType();
    List<Long> rewardRuleIds;
    List<CouponCellRewards> cellRewardsList = JsonMapper.MAPPER.readValue(
        vizSession.getCellRewards(), new TypeReference<List<CouponCellRewards>>() {
        });
    rewardRuleIds = cellRewardsList.stream()
        .flatMap(coupon -> {
          if (coupon.getCells() == null) return Stream.empty();
          return coupon.getCells().stream()
              .filter(cell -> Boolean.TRUE.equals(cell.getIsCollected()))
              .map(CellReward::getRewardRuleId);
        })
        .toList();
    List<Integer> ruleIdsAsInt = rewardRuleIds.stream()
        .map(Long::intValue)
        .toList();
    var accrualMono = executeDebit(mobile, gameType, sessionId, userId, ruleIdsAsInt);
    return accrualMono.flatMap(accrualResp -> visualisationUserGameService.updateStatus(vizSession.getId(), "SUCCESS")
            .then(visualisationRedisService.cleanupSession(sessionId, userId))
            .then(Mono.defer(() -> {
              List<Reward> rewards = List.of();
              if (accrualResp.getRewards() != null && !accrualResp.getRewards().isEmpty()) {
                rewards = accrualResp.getRewards().stream()
                    .map(r -> Reward.builder()
                        .id(r.getObjectId() != null ? Long.parseLong(r.getObjectId()) : 0L)
                        .url(r.getImageBasic())
                        .value((int) r.getCount())
                        .prizeSubType(PrizeSubType.valueOf(r.getSubType()))
                        .type(PrizeType.valueOf(r.getType()))
                        .description(r.getDescription())
                        .name(r.getName())
                        .build())
                    .toList();
              }
              int totalPrize = rewards.stream()
                  .mapToInt(Reward::getValue)
                  .sum();
              return Mono.just(GameCompleteResult.builder()
                  .status(PlayStatusResponse.SUCCESS)
                  .rewards(rewards)
                  .consumables(List.of())
                  .totalPrize(totalPrize)
                  .build());
            })))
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
          .transactionId(sessionId)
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
          vizSession.getCombinations(), new TypeReference<List<CouponCombination>>() {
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
    return visualisationRedisService.getProgressBarTarget(sessionId)
        .flatMap(targetCount ->
            visualisationRedisService.getSessionTickets(sessionId, userId)
                .collectList()
                .map(tickets -> BonusGamePlayStatus.builder()
                    .status(PlayStatusResponse.IN_PROGRESS)
                    .progressBar(targetCount)
                    .tickets(tickets.stream()
                        .map(t -> PlayTicketData.builder()
                            .barCode(t.barCode())
                            .prizeNumbers(prizeNumbersByBarcode.getOrDefault(t.barCode(), List.of()))
                            .build())
                        .toList())
                    .build())
        );
  }

  private Mono<BonusGamePlayStatus> handleNumberClick(String sessionId,
                                                      Long userId,
                                                      VisualisationUserGameEntity vizSession,
                                                      Integer step,
                                                      Integer number,
                                                      List<String> barcodes) {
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
                      return processProgressAndPrizes(
                          sessionId, userId, vizSession, number, barcodes);
                    });
              });
        });
  }

  private Mono<BonusGamePlayStatus> processProgressAndPrizes(String sessionId,
                                                             Long userId,
                                                             VisualisationUserGameEntity vizSession,
                                                             Integer number,
                                                             List<String> barcodes) {
    return Mono.zip(
        visualisationRedisService.getProgressBarTarget(sessionId),
        visualisationRedisService.getClosedTotal(sessionId),
        visualisationRedisService.getSessionTickets(sessionId, userId).collectList()
    ).flatMap(tuple -> {
      var targetCount = tuple.getT1();
      var closedTotal = tuple.getT2();
      var allTickets = tuple.getT3();
      var totalMarked = allTickets.stream()
          .mapToInt(t -> {
            int count = 0;
            var selected = t.selectedNumbers();
            var prizes = t.prizeNumbers();
            for (int i = 0; i < selected.length; i++) {
              if (selected[i] == 1 && prizes[i] == 0) {
                count++;
              }
            }
            return count;
          }).sum();
      var progress = totalMarked - closedTotal;
      var barClosed = targetCount > 0 && progress >= targetCount;
      int filledSteps = barClosed ? targetCount : progress;
      var progressBarMono = barClosed ? visualisationRedisService.setClosedTotal(sessionId, totalMarked)
          .then(handleProgressBarClosed(sessionId, userId, vizSession, barcodes, allTickets)) : Mono.empty();
      Mono<CellPrizeResult> cellPrize = checkCellPrize(sessionId, vizSession, number, barcodes);
      return progressBarMono
          .then(cellPrize.defaultIfEmpty(new CellPrizeResult(List.of())))
          .map(cellResult -> {
            var prizeNumbersByBarcode = extractPrizeNumbers(vizSession);
            var ticketDataList = barcodes.stream()
                .map(barCode -> PlayTicketData.builder()
                    .barCode(barCode)
                    .prizeNumbers(prizeNumbersByBarcode.getOrDefault(barCode, List.of()))
                    .build())
                .toList();
            List<PlayRewardData> allRewards = new ArrayList<>(cellResult.rewards());
            return BonusGamePlayStatus.builder()
                .status(PlayStatusResponse.IN_PROGRESS)
                .progressBar(targetCount)
                .filledSteps(filledSteps)
                .tickets(ticketDataList)
                .rewards(allRewards.isEmpty() ? null : allRewards)
                .build();
          });
    });
  }

  private Mono<Void> handleProgressBarClosed(String sessionId, Long userId, VisualisationUserGameEntity vizSession,
                                             List<String> barcodes,
                                             List<VisualisationRedisService.TicketRedisData> allTickets) {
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
    return paymentRulesService.getRulesByMnemonic(vizSession.getGameType())
        .collectList()
        .flatMap(rulesList -> {
          var allRewardRuleIds = rulesList.stream()
              .flatMap(r -> r.getVisualisationRewardRuleIds().stream())
              .toList();
          if (allRewardRuleIds.isEmpty()) {
            return Mono.empty();
          }
          var rewardRuleId = allRewardRuleIds.get(random.nextInt(allRewardRuleIds.size()));
          return rewardService.getRandomRewardByRandomId(rewardRuleId)
              .flatMap(reward -> {
                if (reward.getType().equals(PrizeType.EMPTY)) {
                  return Mono.empty();
                }
                return addCellReward(vizSession, chosenNumber.barCode(),
                    chosenNumber.number(), rewardRuleId, "PROGRESS_BAR")
                    .then(visualisationRedisService.setPrizeNumberBit(
                        sessionId, userId, chosenNumber.barCode(), chosenNumber.index()));
              });
        })
        .then();
  }

  private Mono<CellPrizeResult> checkCellPrize(String sessionId,
                                               VisualisationUserGameEntity visualisationUserGame,
                                               Integer number,
                                               List<String> barcodes) {
    List<CouponCellRewards> cellRewardsList;
    try {
      cellRewardsList = JsonMapper.MAPPER.readValue(
          visualisationUserGame.getCellRewards(), new TypeReference<List<CouponCellRewards>>() {
          });
    } catch (Exception e) {
      log.error("Failed to parse cell rewards: {}", e.getMessage());
      return Mono.just(new CellPrizeResult(List.of()));
    }
    List<Mono<PlayRewardData>> rewards = new ArrayList<>();
    for (var barCode : barcodes) {
      var foundCell = findCellReward(cellRewardsList, barCode, number);
      if (foundCell != null) {
        var bc = barCode;
        rewards.add(markCellRewardCollected(visualisationUserGame, bc, number)
            .then(rewardService.getRandomRewardByRandomId(foundCell.getRewardRuleId()))
            .flatMap(reward -> {
              if (reward.getType().equals(PrizeType.EMPTY)) {
                return Mono.empty();
              }
              return Mono.just(toPlayReward(reward));
            })
        );
      }
    }
    if (rewards.isEmpty()) {
      return Mono.just(new CellPrizeResult(List.of()));
    }
    return Flux.merge(rewards)
        .collectList()
        .map(CellPrizeResult::new);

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
          visualisationUserGame.getCombinations(), new TypeReference<List<CouponCombination>>() {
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
          visualisationUserGame.getCombinations(), new TypeReference<List<CouponCombination>>() {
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
        .thenReturn(BonusGamePlayStatus.error("fraud.detected"));
  }

  private Mono<Void> addCellReward(VisualisationUserGameEntity vizSession,
                                   String barCode, Integer number,
                                   Long rewardRuleId, String rewardSource) {
    try {
      List<CouponCellRewards> cellRewardsList = JsonMapper.MAPPER.readValue(
          vizSession.getCellRewards(), new TypeReference<List<CouponCellRewards>>() {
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
          vizSession.getCellRewards(), new TypeReference<List<CouponCellRewards>>() {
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

  private PlayRewardData toPlayReward(Reward reward) {
    return PlayRewardData.builder()
        .id(reward.getId())
        .url(reward.getUrl())
        .iconUrl(reward.getUrl())
        .value(reward.getValue())
        .prizeSubType(reward.getPrizeSubType())
        .type(reward.getType())
        .description(reward.getDescription())
        .name(reward.getName())
        .build();
  }

  private record FreeNumber(String barCode, int number, int index) {
  }

  private record CellPrizeResult(List<PlayRewardData> rewards) {
  }

  private record ProgressBarResult(String barCode, Integer prizeNumber) {
  }
}
