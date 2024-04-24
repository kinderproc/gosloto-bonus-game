package org.orglot.gosloto.bonus.games.client.operations.main;

import com.google.protobuf.Empty;
import io.grpc.ManagedChannel;
import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.GrpcMapper;
import org.orglot.bonus.games.model.request.BonusGameBuy;
import org.orglot.bonus.games.model.request.BonusGameEnd;
import org.orglot.bonus.games.model.request.BonusGamePlay;
import org.orglot.bonus.games.model.response.ActiveBonusGames;
import org.orglot.bonus.games.model.response.AvailableBonusGames;
import org.orglot.bonus.games.model.response.BonusGameBuyStatus;
import org.orglot.bonus.games.model.response.BonusGameCollection;
import org.orglot.bonus.games.model.response.BonusGameConfigOrLastSession;
import org.orglot.bonus.games.model.response.BonusGamePlayStatus;
import org.orglot.bonus.games.model.response.BonusGameTransferStatus;
import org.orglot.bonus.games.model.response.GameCompleteResult;
import org.orglot.bonus.games.model.response.GameTypeResponse;
import org.orglot.bonus.games.model.response.LastSession;
import org.orglot.gosloto.bonus.games.grpc.ActiveBonusGamesResponse;
import org.orglot.gosloto.bonus.games.grpc.AvailableBonusGamesResponse;
import org.orglot.gosloto.bonus.games.grpc.BonusGamePlayRequest;
import org.orglot.gosloto.bonus.games.grpc.GetBonusGameConfigRequest;
import org.orglot.gosloto.bonus.games.grpc.GetUserCollectionRequest;
import org.orglot.gosloto.bonus.games.grpc.ReactorGrpcBonusGameServiceGrpc;
import org.orglot.gosloto.bonus.games.grpc.model.NullableString;
import org.orglot.gosloto.bonus.games.grpc.model.NullableStringList;
import org.orglot.gosloto.bonus.games.grpc.model.StringList;
import reactor.core.publisher.Mono;

import java.util.Collections;
import java.util.List;
import java.util.UUID;
import javax.validation.constraints.NotNull;

@Slf4j
public class BonusGameOperationsImpl implements BonusGameOperations {

    private final ReactorGrpcBonusGameServiceGrpc.ReactorGrpcBonusGameServiceStub bonusGameService;

    public BonusGameOperationsImpl(ManagedChannel channel) {
        this.bonusGameService = ReactorGrpcBonusGameServiceGrpc.newReactorStub(channel);
    }

    /**
     * Получение доступных бонусных игр
     * @return список с наименованиями игр
     */
    @Override
    @Deprecated
    public Mono<AvailableBonusGames> getAvailableBonusGames() {
        return bonusGameService.getAvailableBonusGames(Empty.getDefaultInstance())
                .filter(AvailableBonusGamesResponse::hasBonusGamesList)
                .map(AvailableBonusGamesResponse::getBonusGamesList)
                .filter(NullableStringList::hasData)
                .map(NullableStringList::getData)
                .map(StringList::getDataList)
                .flatMapIterable(list -> list)
                .filter(NullableString::hasValue)
                .map(NullableString::getValue)
                .collectList()
                .map(list -> AvailableBonusGames.builder().bonusGamesList(list).build())
                .defaultIfEmpty(AvailableBonusGames.empty())
                .doOnError(error -> log.error("Error when getAvailableBonusGames: {}", error.getMessage()));
    }

    /**
     * Получение активных бонусных игр
     * @return список с наименованиями игр и соответствующими кодами
     */
    @Override
    public Mono<ActiveBonusGames> getActiveBonusGames() {
        return bonusGameService.getActiveBonusGames(Empty.getDefaultInstance())
                .map(ActiveBonusGamesResponse::getGamesList)
                .flatMapIterable(list -> list)
                .map(gameType -> GameTypeResponse.builder().gameName(gameType.getGameName()).code(gameType.getCode()).build())
                .collectList()
                .map(games -> ActiveBonusGames.builder().games(games).build())
                .defaultIfEmpty(ActiveBonusGames.empty())
                .doOnError(error -> log.error("Error when getActiveBonusGames: {}", error.getMessage()));
    }

    /**
     * Получение активной сессии пользователя по типу игры,
     * в случае ее отсутствия - всех возможных ставок игры (режимов, доступных пазлов и т.п.)
     *
     * @param gameType - название игры
     * @param userId   - идентификатор пользователя
     * @return UUID активной сессии или возможные ставки игры (конфигурации)
     */
    @Override
    public Mono<BonusGameConfigOrLastSession> getBonusGameConfig(long userId, @NotNull String gameType) {
        return bonusGameService.getBonusGameConfig(GetBonusGameConfigRequest.newBuilder().setGameType(gameType).setUserId(userId).build())
                .map(response -> BonusGameConfigOrLastSession.builder()
                        .sessionUUID(response.getSessionUUID().hasValue() ? UUID.fromString(response.getSessionUUID().getValue()) : null)
                        .gameConfig(GrpcMapper.toAbstractGameConfig(response.getGameConfig()))
                        .lastSession(response.getLastSession().hasValue() ? LastSession.builder()
                                .price(response.getLastSession().getValue().getPrice().hasValue() ?
                                        response.getLastSession().getValue().getPrice().getValue() : null)
                                .modeNumber(response.getLastSession().getValue().getModeNumber().hasValue() ?
                                        response.getLastSession().getValue().getModeNumber().getValue() : null)
                                .sessionUUID(UUID.fromString(response.getLastSession().getValue().getSessionUUID()))
                                .prize(response.getLastSession().getValue().getPrize())
                                .scale(response.getLastSession().getValue().getScaleMap())
                                .build() : null)
                        .scalePositionWithPuzzleItemList(response.getScalePositionWithPuzzleItemListCount() > 0 ?
                                GrpcMapper.toScalePositionWithPuzzleItemList(response.getScalePositionWithPuzzleItemListList()) : null)
                        .build()
                )
                .defaultIfEmpty(BonusGameConfigOrLastSession.empty())
                .doOnError(error -> log.error("Error when getBonusGameConfig: {}", error.getMessage()));
    }

    /**
     * Покупка игры пользователя (валидация данных, списание бонусов пользователя через SAP, создание сессии игры - в случае успеха)
     * @param gameBuy - информация для покупки бонусной игры пользователем
     * @return информация по статусу покупки (при успешном списании - uuid сессии, иначе информация об ошибке)
     */
    @Override
    public Mono<BonusGameBuyStatus> buy(BonusGameBuy gameBuy) {
        return bonusGameService.buy(GrpcMapper.toBonusGameBuyRequest(gameBuy))
                .map(GrpcMapper::toBonusGameBuyStatus)
                .defaultIfEmpty(BonusGameBuyStatus.empty())
                .doOnError(error -> log.error("Error when buy: {}", error.getMessage()));
    }

    /**
     * Статус покупки игры (состояние оплаты)
     * @param sessionUUID - UUID сессии игры
     * @param userId - идентификатор пользователя
     * @return информация по статусу покупки (при успешном списании - uuid сессии, иначе информация об ошибке)
     */
    @Override
    public Mono<BonusGameBuyStatus> buyStatus(UUID sessionUUID, long userId) {
        return bonusGameService.buyStatus(GrpcMapper.toBonusGameBuyStatusRequest(sessionUUID, userId))
                .map(GrpcMapper::toBonusGameBuyStatus)
                .defaultIfEmpty(BonusGameBuyStatus.empty())
                .doOnError(error -> log.error("Error when buyStatus: {}", error.getMessage()));
    }

    /**
     * Запуск игры пользователя (реализации отличаются в зависимости от категории игры)
     * @param gamePlay - информация для запуска игры
     * @return результаты запуска игры, либо информация об ошибке при запуске
     */
    @Override
    public Mono<BonusGamePlayStatus> play(BonusGamePlay gamePlay) {
        return bonusGameService.play(GrpcMapper.toBonusGamePlayRequest(gamePlay))
                .map(GrpcMapper::toBonusGamePlayStatus)
                .defaultIfEmpty(BonusGamePlayStatus.empty())
                .doOnError(error -> log.error("Error when play: {}", error.getMessage()));
    }

    /**
     * Статус запуска игры (состояние сессии) (реализации отличаются в зависимости от категории игры)
     * @param sessionUUID UUID сессии игры
     * @param userId идентификатор пользователя
     * @return информация по статусу запуска игры (результаты запуска игры, либо информация об ошибке при запуске)
     */
    @Override
    public Mono<BonusGamePlayStatus> playStatus(UUID sessionUUID, long userId) {
        return bonusGameService.playStatus(BonusGamePlayRequest.newBuilder().setUserId(userId).setUuid(sessionUUID.toString()).build())
                .map(GrpcMapper::toBonusGamePlayStatus)
                .defaultIfEmpty(BonusGamePlayStatus.empty())
                .doOnError(error -> log.error("Error when playStatus: {}", error.getMessage()));
    }

    /**
     * Получение списка элементов пазла, полученных пользователем
     * @param userId идентификатор пользователя
     * @return список элементов пазлов
     */
    @Override
    public Mono<List<BonusGameCollection>> getUserCollection(long userId) {
        return bonusGameService.getUserCollection(GetUserCollectionRequest.newBuilder().setUserId(userId).build())
                .map(GrpcMapper::toBonusGameCollectionList)
                .defaultIfEmpty(Collections.emptyList())
                .doOnError(error -> log.error("Error when getUserCollection: {}", error.getMessage()));
    }

    /**
     * Завершение сессии по бонусной игре пользователем (реализации отличаются в зависимости от категории игры)
     * @param bonusGameEnd
     * @return - null в случае ошибки при завершении, в противном случае - информация о завершении
     */
    @Override
    public Mono<GameCompleteResult> bonusGameEnd(BonusGameEnd bonusGameEnd) {
        return bonusGameService.complete(GrpcMapper.toBonusGameCompleteRequest(bonusGameEnd))
                .map(GrpcMapper::toGameCompleteResult)
                .defaultIfEmpty(GameCompleteResult.empty())
                .doOnError(error -> log.error("Error when bonusGameEnd: {}", error.getMessage()));
    }

    /**
     * @deprecated
     *
     * Статус выплаты
     * @param sessionUUID сессия пользователя
     * @param userId идентификатор пользователя
     * @return статус покупки, в случае статуса ERROR информация об ошибке
     */
    @Deprecated
    @Override
    public Mono<BonusGameTransferStatus> transferStatus(UUID sessionUUID, long userId) {
        return bonusGameService.transferStatus(BonusGamePlayRequest.newBuilder().setUuid(sessionUUID.toString()).setUserId(userId).build())
                .map(GrpcMapper::toBonusGameTransferStatus)
                .defaultIfEmpty(BonusGameTransferStatus.empty())
                .doOnError(error -> log.error("Error when transferStatus: {}", error.getMessage()));
    }

}
