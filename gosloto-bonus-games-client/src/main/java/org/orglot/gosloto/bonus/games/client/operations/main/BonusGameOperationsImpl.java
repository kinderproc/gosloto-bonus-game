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
import org.orglot.bonus.games.model.response.BonusGameConfigOrUserSession;
import org.orglot.bonus.games.model.response.BonusGamePlayStatus;
import org.orglot.bonus.games.model.response.BonusGameTransferStatus;
import org.orglot.bonus.games.model.response.GameCompleteResult;
import org.orglot.bonus.games.model.response.GameTypeResponse;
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

    @Override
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
                .defaultIfEmpty(AvailableBonusGames.builder().bonusGamesList(Collections.emptyList()).build());
    }

    @Override
    public Mono<ActiveBonusGames> getActiveBonusGames() {
        return bonusGameService.getActiveBonusGames(Empty.getDefaultInstance())
                .map(ActiveBonusGamesResponse::getGamesList)
                .flatMapIterable(list -> list)
                .map(gameType -> GameTypeResponse.builder().gameName(gameType.getGameName()).code(gameType.getCode()).build())
                .collectList()
                .map(games -> ActiveBonusGames.builder().games(games).build())
                .defaultIfEmpty(ActiveBonusGames.builder().games(Collections.emptyList()).build());
    }

    @Override
    public Mono<BonusGameConfigOrUserSession> getBonusGameConfig(long userId, @NotNull String gameType) {
        return bonusGameService.getBonusGameConfig(GetBonusGameConfigRequest.newBuilder().setGameType(gameType).setUserId(userId).build())
                .map(response -> BonusGameConfigOrUserSession.builder()
                        .sessionUUID(response.hasSessionUUID() ? UUID.fromString(response.getSessionUUID().getValue()) : null)
                        .gameConfig(GrpcMapper.toAbstractGameConfig(response.getGameConfig()))
                        .scalePositionWithPuzzleItemList(response.getScalePositionWithPuzzleItemListCount() > 0 ?
                                GrpcMapper.toScalePositionWithPuzzleItemList(response.getScalePositionWithPuzzleItemListList()) : null)
                        .build()
                )
                .defaultIfEmpty(BonusGameConfigOrUserSession.builder().build());

    }

    @Override
    public Mono<BonusGameBuyStatus> buy(BonusGameBuy gameBuy) {
        return bonusGameService.buy(GrpcMapper.toBonusGameBuyRequest(gameBuy))
                .map(GrpcMapper::toBonusGameBuyStatus)
                .defaultIfEmpty(BonusGameBuyStatus.builder().build());
    }

    @Override
    public Mono<BonusGameBuyStatus> buyStatus(UUID sessionUUID, long userId) {
        return bonusGameService.buyStatus(GrpcMapper.toBonusGameBuyStatusRequest(sessionUUID, userId))
                .map(GrpcMapper::toBonusGameBuyStatus)
                .defaultIfEmpty(BonusGameBuyStatus.builder().build());
    }

    @Override
    public Mono<BonusGamePlayStatus> play(BonusGamePlay gamePlay) {
        return bonusGameService.play(GrpcMapper.toBonusGamePlayRequest(gamePlay))
                .map(GrpcMapper::toBonusGamePlayStatus)
                .defaultIfEmpty(BonusGamePlayStatus.builder().build());
    }

    @Override
    public Mono<BonusGamePlayStatus> playStatus(UUID sessionUUID, long userId) {
        return bonusGameService.playStatus(BonusGamePlayRequest.newBuilder().setUserId(userId).setUuid(sessionUUID.toString()).build())
                .map(GrpcMapper::toBonusGamePlayStatus)
                .defaultIfEmpty(BonusGamePlayStatus.builder().build());
    }

    @Override
    public Mono<List<BonusGameCollection>> getUserCollection(long userId) {
        return bonusGameService.getUserCollection(GetUserCollectionRequest.newBuilder().setUserId(userId).build())
                .map(GrpcMapper::toBonusGameCollectionList)
                .defaultIfEmpty(Collections.emptyList());
    }

    @Override
    public Mono<GameCompleteResult> bonusGameEnd(BonusGameEnd bonusGameEnd) {
        return bonusGameService.complete(GrpcMapper.toBonusGameCompleteRequest(bonusGameEnd))
                .map(GrpcMapper::toGameCompleteResult)
                .defaultIfEmpty(GameCompleteResult.builder().build());
    }

    @Override
    public Mono<BonusGameTransferStatus> transferStatus(UUID sessionUUID, long userId) {
        return bonusGameService.transferStatus(BonusGamePlayRequest.newBuilder().setUuid(sessionUUID.toString()).setUserId(userId).build())
                .map(GrpcMapper::toBonusGameTransferStatus)
                .defaultIfEmpty(BonusGameTransferStatus.builder().build());
    }

}
