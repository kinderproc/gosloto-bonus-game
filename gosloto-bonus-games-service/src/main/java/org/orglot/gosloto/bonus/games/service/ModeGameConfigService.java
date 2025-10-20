package org.orglot.gosloto.bonus.games.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.BonusGameType;
import org.orglot.bonus.games.model.response.GameModeResponse;
import org.orglot.bonus.games.model.response.PriceAndScaleOfMode;
import org.orglot.bonus.games.model.response.PrizeType;
import org.orglot.bonus.games.model.response.Reward;
import org.orglot.bonus.games.model.response.config.ModeTypeGameConfig;
import org.orglot.gosloto.bonus.games.model.Mode;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class ModeGameConfigService {

  private final BonusGameSettingsService bonusGameSettingsService;
  private final RewardService rewardService;

  /**
   * Получение конфигов по типу игры из свойств сервиса (games-config)
   *
   * @param game - тип игры
   * @return ModeTypeGameConfig
   */
  public Mono<ModeTypeGameConfig> getGameConfig(BonusGameType game, Long userId) {
    return Mono.just(bonusGameSettingsService.getModes(game))
        .flatMapMany(Flux::fromIterable)
        .filter(Mode::isVisible)
        .flatMap(mode -> Objects.isNull(userId) || Objects.isNull(mode.getPuzzleRewardId()) ? buildGameModeResponse(mode, game) :
            buildGameModeResponseWithRandomPuzzleItems(mode, game, userId))
        .collectList()
        .map(gameModeResponseList -> new ModeTypeGameConfig(gameModeResponseList, game.name()));
  }

  private Mono<GameModeResponse> buildGameModeResponseWithRandomPuzzleItems(Mode mode, BonusGameType game, long userId) {
    return rewardService.getRandomRewardByRandomId(mode.getPuzzleRewardId())
        .doOnNext(r -> log.info("Game mode reward: {}", r))
        .flatMap(reward -> rewardService.determineARandomUserPuzzleItem(reward, userId)
            .doOnNext(r -> log.info("Game mode reward1: {}", r))
            .next()
            .map(puzzleItem -> rewardService.fillRewardByPuzzleItemInfo(reward, puzzleItem))
            .defaultIfEmpty(reward)
            .map(r -> buildGameModeResponse(mode, game, r))
        );
  }

  private Mono<GameModeResponse> buildGameModeResponse(Mode mode, BonusGameType game) {
    return Mono.just(buildGameModeResponse(mode, game, null));
  }

  private GameModeResponse buildGameModeResponse(Mode mode, BonusGameType game, Reward reward) {
    var scale = List.of(PriceAndScaleOfMode.builder()
        .price(mode.getPrice())
        .scale(bonusGameSettingsService.getScale(game.name(), mode.getPrice()))
        .build());

    return GameModeResponse.builder()
        .description(mode.getDescription())
        .modeNumber(mode.getNumber())
        .priceSegment(mode.getPrice())
        .puzzleReward(
            Objects.nonNull(reward) && PrizeType.RANDOM_PUZZLE_ITEM_NOT_USED.equals(reward.getType()) && Objects.nonNull(reward.getUrl()) ?
                reward : null
        )
        .priceAndScale(scale)
        .build();
  }
}
