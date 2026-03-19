package org.orglot.gosloto.bonus.games.service.game.process.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.orglot.gosloto.bonus.games.model.VisualisationUserGameEntity;
import org.orglot.gosloto.bonus.games.properties.AppProperties;
import org.orglot.gosloto.bonus.games.service.BonusGameSettingsService;
import org.orglot.gosloto.bonus.games.service.PaymentRulesService;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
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
                                     RewardService rewardService,
                                     GrpcGoslotoAccrualClient accrualClient,
                                     PaymentRulesService paymentRulesService,
                                     AppProperties appProperties,
                                     VisualisationUserGameService visualisationUserGameService,
                                     VisualisationRedisService visualisationRedisService) {
    super(userSessionService, bingoStepGameBuyService, accrualClient, paymentRulesService, appProperties);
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
  public boolean supportedGame(BonusGameType game) {
    return BonusGameSpecType.BINGO_STEP.equals(bonusGameSettingsService.getSpecType(game));
  }

  @Override
  public Mono<BonusGameBuyStatus> buyGame(BonusGameBuy gameBuy) {
    return super.buyGame(gameBuy);
  }

  @Override
  public Mono<GameCompleteResult> completeBonusGame(UserSession userSession, Boolean isWin, int score, int avscore, String mobile) {
    return null;
  }

  public Mono<BonusGamePlayStatus> playVisualization(VisualisationUserGameEntity session,
                                                     Integer step,
                                                     Integer number,
                                                     List<String> barcodes) {
    var sessionId = session.getSessionId();
    var userId = session.getUserId();
    return visualisationUserGameService.findBySessionIdAndActiveStatus(sessionId)
        .switchIfEmpty(Mono.defer(() -> {
          log.warn("Visualization session not found: {}", sessionId);
          return Mono.error(new RuntimeException("session.not.found"));
        }))
        .flatMap(visualisationUserGame -> {
          Mono<Void> updateStatus = "START".equals(visualisationUserGame.getStatus()) ?
              visualisationUserGameService.updateStatus(visualisationUserGame.getId(), "IN_PROGRESS") : Mono.empty();
          return updateStatus.then(Mono.defer(() -> {
            if (step == 0 && number == null) {
              return handleInitialization(sessionId, userId);
            }
            if (number == null) {
              return Mono.just(BonusGamePlayStatus.error("number.required"));
            }
            return handleNumberClick(sessionId, userId, visualisationUserGame, step, number, barcodes);
          }));
        })
        .onErrorResume(e -> {
          log.error("Error in playVisualization: {}", e.getMessage());
          return Mono.just(BonusGamePlayStatus.error(e.getMessage()));
        });
  }

  public Mono<GameCompleteResult> completeVisualization(VisualisationUserGameEntity vizSession,
                                                        Long userId,
                                                        String mobile) {
    var sessionId = vizSession.getSessionId();
    var gameType = vizSession.getGameType();
    ObjectMapper om = new ObjectMapper();
    List<Long> rewardRuleIds;
    try {
      List<Map<String, Object>> cellRewardsList = om.readValue(
          vizSession.getCellRewards(), new TypeReference<>() {
          });
      rewardRuleIds = cellRewardsList.stream()
          .flatMap(coupon -> {
            var cells = (List<Map<String, Object>>) coupon.get("cells");
            if (cells == null) {
              return Stream.empty();
            }
            return cells.stream()
                .filter(cell -> Boolean.TRUE.equals(cell.get("is_collected")))
                .map(cell -> ((Number) cell.get("reward_rule_id")).longValue());
          })
          .toList();

    } catch (Exception e) {
      log.error("Failed to parse cell rewards for complete: {}", e.getMessage());
      return Mono.just(GameCompleteResult.error("cell rewards parse error"));
    }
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

  private Mono<BonusGamePlayStatus> handleInitialization(String sessionId, Long userId) {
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
                        log.warn("Fraud: SETBIT returned 1 for number {}", number);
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
          })
          .sum();
      var progress = totalMarked - closedTotal;
      var barClosed = targetCount > 0 && progress >= targetCount;
      Mono<ProgressBarResult> progressBarResult;
      if (barClosed) {
        progressBarResult = visualisationRedisService.setClosedTotal(sessionId, totalMarked)
            .then(handleProgressBarClosed(sessionId, userId, vizSession, barcodes, allTickets));
      } else {
        progressBarResult = Mono.just(new ProgressBarResult(null, null));
      }
      Mono<CellPrizeResult> cellPrize = checkCellPrize(sessionId, vizSession, number, barcodes);
      int filledSteps = barClosed ? 0 : progress;
      return Mono.zip(
          progressBarResult,
          cellPrize
      ).map(results -> {
        var barResult = results.getT1();
        var cellResult = results.getT2();
        var ticketDataList = barcodes.stream()
            .map(bc -> {
              var builder = PlayTicketData.builder().barCode(bc);
              if (barResult.barCode() != null && bc.equals(barResult.barCode()) && barResult.prizeNumber() != null) {
                builder.prizeNumber(barResult.prizeNumber());
              }
              return builder.build();
            })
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

  private Mono<ProgressBarResult> handleProgressBarClosed(String sessionId, Long userId, VisualisationUserGameEntity
      vizSession,
                                                          List<String> barcodes,
                                                          List<VisualisationRedisService.TicketRedisData> allTickets) {
    var matchingTickets = allTickets.stream()
        .filter(t -> barcodes.contains(t.barCode()))
        .toList();
    if (matchingTickets.isEmpty()) {
      return Mono.just(new ProgressBarResult(null, null));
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
      return Mono.just(new ProgressBarResult(null, null));
    }
    var chosenNumber = freeNumbers.get(random.nextInt(freeNumbers.size()));
    return paymentRulesService.getRulesByMnemonic(vizSession.getGameType())
        .collectList()
        .flatMap(rulesList -> {
          var allRewardRuleIds = rulesList.stream()
              .flatMap(r -> r.getVisualisationRewardRuleIds().stream())
              .toList();
          if (allRewardRuleIds.isEmpty()) {
            return Mono.just(new ProgressBarResult(null, null));
          }
          var rewardRuleId = allRewardRuleIds.get(random.nextInt(allRewardRuleIds.size()));
          return rewardService.getRandomRewardByRandomId(rewardRuleId)
              .flatMap(reward -> {
                if (reward.getType().equals(PrizeType.EMPTY)) {
                  return Mono.just(new ProgressBarResult(null, null));
                }
                return addCellReward(vizSession, chosenNumber.barCode(),
                    chosenNumber.number(), rewardRuleId, "PROGRESS_BAR")
                    .then(visualisationRedisService.setPrizeNumberBit(sessionId, userId,
                        chosenNumber.barCode(), chosenNumber.index()))
                    .thenReturn(new ProgressBarResult(chosenNumber.barCode(), chosenNumber.number()));
              });
        });
  }

  private Mono<CellPrizeResult> checkCellPrize(String sessionId,
                                               VisualisationUserGameEntity visualisationUserGame,
                                               Integer number,
                                               List<String> barcodes) {
    ObjectMapper om = new ObjectMapper();
    try {
      List<Map<String, Object>> cellRewardsList = om.readValue(
          visualisationUserGame.getCellRewards(), new TypeReference<>() {
          });
      List<Mono<PlayRewardData>> rewards = new ArrayList<>();
      for (var barCode : barcodes) {
        var foundCell = findCellReward(cellRewardsList, barCode, number);
        if (foundCell != null) {
          Long rewardRuleId = ((Number) foundCell.get("reward_rule_id")).longValue();
          var bc = barCode;
          rewards.add(markCellRewardCollected(visualisationUserGame, bc, number)
              .then(rewardService.getRandomRewardByRandomId(rewardRuleId))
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
    } catch (Exception e) {
      log.error("Failed to parse cell_rewards: {}", e.getMessage());
      return Mono.just(new CellPrizeResult(List.of()));
    }
  }

  private Map<String, Object> findCellReward(List<Map<String, Object>> cellRewardsList,
                                             String barCode, Integer number) {
    for (var couponRewards : cellRewardsList) {
      if (!barCode.equals(couponRewards.get("barCode"))) {
        continue;
      }
      List<Map<String, Object>> cells = (List<Map<String, Object>>) couponRewards.get("cells");
      if (cells == null) {
        continue;
      }
      var found = cells.stream()
          .filter(c -> number.equals(c.get("number")) && Boolean.FALSE.equals(c.get("is_collected")))
          .findFirst()
          .orElse(null);
      if (found != null) {
        return found;
      }
    }
    return null;
  }

  private boolean validateNumberInCombinations(VisualisationUserGameEntity visualisationUserGame,
                                               Integer number,
                                               List<String> barcodes) {
    ObjectMapper om = new ObjectMapper();
    try {
      List<Map<String, Object>> combinations = om.readValue(visualisationUserGame.getCombinations(), new TypeReference<>() {
      });
      return combinations.stream()
          .filter(c -> barcodes.contains(String.valueOf(c.get("barCode"))))
          .anyMatch(c -> {
            List<Integer> numbers = (List<Integer>) c.get("numbers");
            return numbers != null && numbers.contains(number);
          });
    } catch (Exception e) {
      log.error("Failed to parse combinations: {}", e.getMessage());
      return false;
    }
  }

  private Mono<Boolean> setNumberBitsInRedis(String sessionId,
                                             Long userId,
                                             Integer number,
                                             List<String> barcodes,
                                             VisualisationUserGameEntity visualisationUserGame) {
    ObjectMapper om = new ObjectMapper();
    try {
      List<Map<String, Object>> combinations = om.readValue(visualisationUserGame.getCombinations(), new TypeReference<>() {
      });
      List<Mono<Boolean>> operations = new ArrayList<>();
      for (var combo : combinations) {
        String barCode = String.valueOf(combo.get("barCode"));
        if (!barcodes.contains(barCode)) {
          continue;
        }
        List<Integer> numbers = (List<Integer>) combo.get("numbers");
        if (numbers == null || !numbers.contains(number)) {
          continue;
        }
        int index = numbers.indexOf(number);
        operations.add(visualisationRedisService.setSelectedNumberBit(sessionId, userId, barCode, index));
      }
      if (operations.isEmpty()) {
        return Mono.just(true);
      }
      return Flux.merge(operations)
          .filter(alreadySet -> alreadySet)
          .hasElements();
    } catch (Exception e) {
      log.error("Failed to parse combinations for redis write: {}", e.getMessage());
      return Mono.just(true);
    }
  }

  private Mono<BonusGamePlayStatus> resetSessionOnFraud(VisualisationUserGameEntity vizSession,
                                                        Long userId) {
    var sessionId = vizSession.getSessionId();
    log.warn("Fraud detected, resetting session {}", sessionId);
    return visualisationUserGameService.updateStatus(vizSession.getId(), "SUCCESS")
        .then(visualisationRedisService.cleanupSession(sessionId, userId))
        .thenReturn(BonusGamePlayStatus.error("fraud.detected"));
  }

  private Mono<Void> addCellReward(VisualisationUserGameEntity vizSession,
                                   String barCode, Integer number,
                                   Long rewardRuleId, String rewardSource) {
    ObjectMapper om = new ObjectMapper();
    try {
      List<Map<String, Object>> cellRewardsList = om.readValue(vizSession.getCellRewards(), new TypeReference<>() {
      });
      for (var coupon : cellRewardsList) {
        if (barCode.equals(coupon.get("barCode"))) {
          var cells = (List<Map<String, Object>>) coupon.get("cells");
          Map<String, Object> newCell = new LinkedHashMap<>();
          newCell.put("number", number);
          newCell.put("reward_rule_id", rewardRuleId);
          newCell.put("reward_source", rewardSource);
          newCell.put("is_collected", false);
          cells.add(newCell);
          break;
        }
      }
      String updatedJson = om.writeValueAsString(cellRewardsList);
      vizSession.setCellRewards(updatedJson);
      return visualisationUserGameService.updateCellRewards(vizSession.getSessionId(), updatedJson);
    } catch (Exception e) {
      return Mono.error(new RuntimeException("Failed to add cell reward", e));
    }
  }

  private Mono<Void> markCellRewardCollected(VisualisationUserGameEntity vizSession,
                                             String barCode, Integer number) {
    ObjectMapper om = new ObjectMapper();
    try {
      List<Map<String, Object>> cellRewardsList = om.readValue(vizSession.getCellRewards(), new TypeReference<>() {
      });
      for (var coupon : cellRewardsList) {
        if (barCode.equals(coupon.get("barCode"))) {
          var cells = (List<Map<String, Object>>) coupon.get("cells");
          for (var cell : cells) {
            if (number.equals(cell.get("number")) && Boolean.FALSE.equals(cell.get("is_collected"))) {
              cell.put("is_collected", true);
              break;
            }
          }
          break;
        }
      }
      String updatedJson = om.writeValueAsString(cellRewardsList);
      vizSession.setCellRewards(updatedJson);
      return visualisationUserGameService.updateCellRewards(vizSession.getSessionId(), updatedJson);
    } catch (Exception e) {
      return Mono.error(new RuntimeException("Failed to mark collected", e));
    }
  }

  private int countSetBits(int[] bits) {
    int count = 0;
    for (int bit : bits) {
      if (bit == 1) count++;
    }
    return count;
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
