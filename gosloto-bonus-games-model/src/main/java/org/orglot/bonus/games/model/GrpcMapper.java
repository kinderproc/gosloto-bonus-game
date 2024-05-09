package org.orglot.bonus.games.model;

import com.google.protobuf.NullValue;
import com.google.protobuf.Timestamp;
import lombok.experimental.UtilityClass;
import org.orglot.bonus.games.model.request.BonusGameBuy;
import org.orglot.bonus.games.model.request.BonusGameEnd;
import org.orglot.bonus.games.model.request.BonusGamePlay;
import org.orglot.bonus.games.model.response.AllScalePositionsEnrichedPuzzleItem;
import org.orglot.bonus.games.model.response.BonusGameBuyStatus;
import org.orglot.bonus.games.model.response.BonusGameCollection;
import org.orglot.bonus.games.model.response.BonusGameCollectionItem;
import org.orglot.bonus.games.model.response.BonusGameConfigOrLastSession;
import org.orglot.bonus.games.model.response.BonusGamePlayStatus;
import org.orglot.bonus.games.model.response.BonusGameTransferStatus;
import org.orglot.bonus.games.model.response.GameCompleteResult;
import org.orglot.bonus.games.model.response.GameModeResponse;
import org.orglot.bonus.games.model.response.LastSession;
import org.orglot.bonus.games.model.response.PlayStatusResponse;
import org.orglot.bonus.games.model.response.PriceAndScaleOfMode;
import org.orglot.bonus.games.model.response.PurchaseStatus;
import org.orglot.bonus.games.model.response.Reward;
import org.orglot.bonus.games.model.response.ScalePositionWithPuzzleItem;
import org.orglot.bonus.games.model.response.ScalePositionsEnrichedPuzzleItem;
import org.orglot.bonus.games.model.response.config.ModeTypeGameConfig;
import org.orglot.gosloto.bonus.games.grpc.BonusGameBuyRequest;
import org.orglot.gosloto.bonus.games.grpc.BonusGameBuyStatusGrpc;
import org.orglot.gosloto.bonus.games.grpc.BonusGameBuyStatusRequest;
import org.orglot.gosloto.bonus.games.grpc.BonusGameCompleteRequest;
import org.orglot.gosloto.bonus.games.grpc.BonusGameConfigOrLastSessionResponse;
import org.orglot.gosloto.bonus.games.grpc.BonusGamePlayRequest;
import org.orglot.gosloto.bonus.games.grpc.BonusGamePlayStatusGrpc;
import org.orglot.gosloto.bonus.games.grpc.BonusGameTransferStatusGrpc;
import org.orglot.gosloto.bonus.games.grpc.GameCompleteResultGrpc;
import org.orglot.gosloto.bonus.games.grpc.GameModeResponseGrpc;
import org.orglot.gosloto.bonus.games.grpc.GetUserCollectionResponse;
import org.orglot.gosloto.bonus.games.grpc.NullableGameConfig;
import org.orglot.gosloto.bonus.games.grpc.PriceAndScaleOfModeGrpc;
import org.orglot.gosloto.bonus.games.grpc.RewardGrpc;
import org.orglot.gosloto.bonus.games.grpc.model.IntegerList;
import org.orglot.gosloto.bonus.games.grpc.model.NullableBoolean;
import org.orglot.gosloto.bonus.games.grpc.model.NullableInt;
import org.orglot.gosloto.bonus.games.grpc.model.NullableInteger;
import org.orglot.gosloto.bonus.games.grpc.model.NullableLong;
import org.orglot.gosloto.bonus.games.grpc.model.ScalePositionWithPuzzleItemGrpc;
import org.orglot.gosloto.bonus.games.grpc.scale.positions.AllScalePositionsEnrichedPuzzleItemGrpc;
import org.orglot.gosloto.bonus.games.grpc.scale.positions.ScalePositionsEnrichedPuzzleItemGrpc;

import java.sql.Date;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

@UtilityClass
public class GrpcMapper {
    public BonusGameConfigOrLastSession toBonusGameConfigOrLastSession(BonusGameConfigOrLastSessionResponse response) {
        return BonusGameConfigOrLastSession.builder()
                .sessionUUID(response.getSessionUUID().hasValue() ? UUID.fromString(response.getSessionUUID().getValue()) : null)
                .gameConfig(GrpcMapper.toGameConfig(response.getGameConfig()))
                .lastSession(response.getLastSession().hasValue() ? LastSession.builder()
                        .price(response.getLastSession().getValue().getPrice().hasValue() ?
                                response.getLastSession().getValue().getPrice().getValue() : null)
                        .modeNumber(response.getLastSession().getValue().getModeNumber().hasValue() ?
                                response.getLastSession().getValue().getModeNumber().getValue() : null)
                        .sessionUUID(UUID.fromString(response.getLastSession().getValue().getSessionUUID()))
                        .prizes(response.getLastSession().getValue().getPrizes().hasData() ?
                                toIntegerList(response.getLastSession().getValue().getPrizes().getData()) : null)
                        .scale(response.getLastSession().getValue().getScaleMap())
                        .build() : null)
                .scalePositionWithPuzzleItemList(response.getScalePositionWithPuzzleItemListCount() > 0 ?
                        GrpcMapper.toScalePositionWithPuzzleItemList(response.getScalePositionWithPuzzleItemListList()) : null)
                .build();
    }

    public List<Integer> toIntegerList(IntegerList integerList) {
        return integerList.getDataList().stream()
                .filter(NullableInteger::hasValue)
                .map(NullableInteger::getValue)
                .collect(Collectors.toList());
    }

    public ModeTypeGameConfig toGameConfig(NullableGameConfig gameConfig) {
        if (gameConfig.hasValue()) {
            return new ModeTypeGameConfig(toModeList(gameConfig.getValue().getModesList()), gameConfig.getValue().getGameType());
        }
        return null;
    }

    public List<GameModeResponse> toModeList(List<GameModeResponseGrpc> modes) {
        return modes.stream()
                .map(mode -> GameModeResponse.builder()
                        .modeNumber(mode.getModeNumber())
                        .priceAndScale(toPriceAndScaleOfModeList(mode.getPriceAndScaleList()))
                        .description(mode.getDescription().hasValue() ? mode.getDescription().getValue() : null)
                        .build())
                .collect(Collectors.toList());
    }

    private List<PriceAndScaleOfMode> toPriceAndScaleOfModeList(List<PriceAndScaleOfModeGrpc> priceAndScaleOfModeGrpcList) {
        return priceAndScaleOfModeGrpcList.stream()
                .map(priceAndScaleOfModeGrpc -> PriceAndScaleOfMode.builder()
                        .price(priceAndScaleOfModeGrpc.getPrice())
                        .scale(priceAndScaleOfModeGrpc.getScaleMap())
                        .build()
                )
                .collect(Collectors.toList());
    }

    public List<ScalePositionWithPuzzleItem> toScalePositionWithPuzzleItemList(List<ScalePositionWithPuzzleItemGrpc> items) {
        return items.stream()
                .map(item -> ScalePositionWithPuzzleItem.builder()
                        .url(item.getUrl())
                        .price(item.getPrice())
                        .nominalID(item.getNominalId())
                        .puzzleItemId(item.getPuzzleItemId())
                        .build())
                .collect(Collectors.toList());
    }

    public BonusGameBuyRequest toBonusGameBuyRequest(BonusGameBuy gameBuy) {
        return BonusGameBuyRequest.newBuilder()
                .setGameType(gameBuy.getGameType())
                .setMobile(gameBuy.getMobile())
                .setUserId(gameBuy.getUserId())
                .setMode(Objects.nonNull(gameBuy.getMode()) ? NullableInt.newBuilder().setValue(gameBuy.getMode()).build() :
                        NullableInt.newBuilder().setNull(NullValue.NULL_VALUE).build())
                .setPrice(Objects.nonNull(gameBuy.getPrice()) ? NullableInt.newBuilder().setValue(gameBuy.getPrice()).build() :
                        NullableInt.newBuilder().setNull(NullValue.NULL_VALUE).build())
                .setNominalID(Objects.nonNull(gameBuy.getNominalID()) ? NullableLong.newBuilder().setValue(gameBuy.getNominalID()).build() :
                        NullableLong.newBuilder().setNull(NullValue.NULL_VALUE).build())
                .build();
    }

    public BonusGameBuyStatus toBonusGameBuyStatus(BonusGameBuyStatusGrpc bonusGameBuyStatusGrpc) {
        return BonusGameBuyStatus.builder()
                .error(bonusGameBuyStatusGrpc.getError().hasValue() ? bonusGameBuyStatusGrpc.getError().getValue() : null)
                .status(PurchaseStatus.valueOf(bonusGameBuyStatusGrpc.getStatus().name()))
                .sessionUUID(bonusGameBuyStatusGrpc.getSessionUUID().hasValue() ?
                        UUID.fromString(bonusGameBuyStatusGrpc.getSessionUUID().getValue()) : null)
                .build();
    }

    public BonusGameBuyStatusRequest toBonusGameBuyStatusRequest(UUID sessionUUID, long userId) {
        return BonusGameBuyStatusRequest.newBuilder()
                .setUserId(userId)
                .setUuid(sessionUUID.toString())
                .build();
    }

    public BonusGamePlayRequest toBonusGamePlayRequest(BonusGamePlay gamePlay) {
        return BonusGamePlayRequest.newBuilder()
                .setUuid(gamePlay.getSessionUUID().toString())
                .setUserId(gamePlay.getUserId())
                .build();
    }

    public BonusGamePlayStatus toBonusGamePlayStatus(BonusGamePlayStatusGrpc bonusGamePlayStatusGrpc) {
        return BonusGamePlayStatus.builder()
                .error(bonusGamePlayStatusGrpc.getError().hasValue() ? bonusGamePlayStatusGrpc.getError().getValue() : null)
                .prizes(bonusGamePlayStatusGrpc.getPrizes().hasData() ? toIntegerList(bonusGamePlayStatusGrpc.getPrizes().getData()) : null)
                .sessionUUID(bonusGamePlayStatusGrpc.getSessionUUID().hasValue() ?
                        UUID.fromString(bonusGamePlayStatusGrpc.getSessionUUID().getValue()) : null)
                .scale(bonusGamePlayStatusGrpc.getScaleMap())
                .status(PlayStatusResponse.valueOf(bonusGamePlayStatusGrpc.getStatus().name()))
                .build();
    }

    public static List<BonusGameCollection> toBonusGameCollectionList(GetUserCollectionResponse response) {
        if (response.getGetUserCollectionElementsCount() > 0) {
            return response.getGetUserCollectionElementsList().stream()
                    .map(element -> BonusGameCollection.builder()
                            .gameType(element.getGameType())
                            .createDate(timestampToDate(element.getCreateDate()))
                            .puzzleID(element.getPuzzleID())
                            .puzzleURL(element.getPuzzleURL())
                            .puzzleItems(element.getPuzzleItemsList().stream()
                                    .map(item -> BonusGameCollectionItem.builder().id(item.getId()).url(item.getUrl()).build())
                                    .collect(Collectors.toList()))
                            .build())
                    .collect(Collectors.toList());
        }
        return Collections.emptyList();
    }

    public static java.sql.Date timestampToDate(Timestamp timestamp) {
        if (Timestamp.getDefaultInstance().equals(timestamp)) {
            return null;
        }
        Instant instant = Instant.ofEpochSecond(timestamp.getSeconds(), timestamp.getNanos());
        return new Date(instant.toEpochMilli());
    }

    public static BonusGameCompleteRequest toBonusGameCompleteRequest(BonusGameEnd bonusGameEnd) {
        return BonusGameCompleteRequest.newBuilder()
                .setUuid(bonusGameEnd.getSessionUUID().toString())
                .setUserId(bonusGameEnd.getUserId())
                .setIsWin(Objects.nonNull(bonusGameEnd.getIsWin()) ?
                        NullableBoolean.newBuilder().setValue(bonusGameEnd.getIsWin()).build() :
                        NullableBoolean.newBuilder().setNull(NullValue.NULL_VALUE).build())
                .setMobile(bonusGameEnd.getMobile())
                .build();
    }

    public static GameCompleteResult toGameCompleteResult(GameCompleteResultGrpc completeResultGrpc) {
        return GameCompleteResult.builder()
                .totalPrize(completeResultGrpc.getTotalPrize())
                .rewards(completeResultGrpc.getRewards().hasRewards() ?
                        toReward(completeResultGrpc.getRewards().getRewards().getRewardList()) : null)
                .status(PlayStatusResponse.valueOf(completeResultGrpc.getStatus().name()))
                .error(completeResultGrpc.getError().hasValue() ? completeResultGrpc.getError().getValue() : null)
                .build();
    }

    public static List<Reward> toReward(List<RewardGrpc> rewardGrpc) {
        if (Objects.isNull(rewardGrpc)) {
            return Collections.emptyList();
        }
        return rewardGrpc.stream()
                .map(rg -> Reward.builder()
                        .id(rg.getId())
                        .url(rg.getUrl())
                        .value(rg.getValue().hasValue() ? rg.getValue().getValue() : null)
                        .build()
                )
                .collect(Collectors.toList());
    }

    public static BonusGameTransferStatus toBonusGameTransferStatus(BonusGameTransferStatusGrpc bonusGameTransferStatusGrpc) {
        return BonusGameTransferStatus.builder()
                .status(PurchaseStatus.valueOf(bonusGameTransferStatusGrpc.getStatus().name()))
                .error(bonusGameTransferStatusGrpc.getError().hasValue() ? bonusGameTransferStatusGrpc.getError().getValue() : null)
                .build();
    }

    public static ScalePositionsEnrichedPuzzleItem toScalePositionsEnrichedPuzzleItem(ScalePositionsEnrichedPuzzleItemGrpc grpc) {
        return ScalePositionsEnrichedPuzzleItem.builder()
                .gameType(grpc.getGameType())
                .scalePositionWithPuzzleItemList(
                        GrpcMapper.toScalePositionWithPuzzleItemList(grpc.getScalePositionWithPuzzleItemListList())
                )
                .build();
    }

    public static AllScalePositionsEnrichedPuzzleItem toAllScalePositionsEnrichedPuzzleItem(AllScalePositionsEnrichedPuzzleItemGrpc grpc) {
        return AllScalePositionsEnrichedPuzzleItem.builder()
                .items(toScalePositionsEnrichedPuzzleItemList(grpc.getItemsList()))
                .build();
    }

    public static List<ScalePositionsEnrichedPuzzleItem> toScalePositionsEnrichedPuzzleItemList(
            List<ScalePositionsEnrichedPuzzleItemGrpc> items) {
        return items.stream()
                .map(item -> ScalePositionsEnrichedPuzzleItem.builder()
                        .scalePositionWithPuzzleItemList(
                                GrpcMapper.toScalePositionWithPuzzleItemList(item.getScalePositionWithPuzzleItemListList())
                        )
                        .gameType(item.getGameType())
                        .build())
                .collect(Collectors.toList());
    }
}
