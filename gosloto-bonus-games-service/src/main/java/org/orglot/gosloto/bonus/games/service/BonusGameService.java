package org.orglot.gosloto.bonus.games.service;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.gosloto.ticket.client.TicketServiceClient;
import org.oglot.gosloto.ticket.common.model.TicketDTO;
import org.orglot.bonus.games.model.request.BonusGameBuy;
import org.orglot.bonus.games.model.request.BonusGameEnd;
import org.orglot.bonus.games.model.request.BonusGamePlay;
import org.orglot.bonus.games.model.response.BonusGameBuyStatus;
import org.orglot.bonus.games.model.response.BonusGameConfigOrUserSession;
import org.orglot.bonus.games.model.response.BonusGamePlayStatus;
import org.orglot.bonus.games.model.response.BonusGameTransferStatus;
import org.orglot.bonus.games.model.response.PurchaseStatus;
import org.orglot.bonus.games.model.response.ScalePositionWithPuzzleItem;
import org.orglot.bonus.games.model.response.config.AbstractGameConfig;
import org.orglot.gosloto.app.model.shop.games.instant.InstantPlayData;
import org.orglot.gosloto.app.model.shop.games.instant.request.InstantPlayRequest;
import org.orglot.gosloto.app.model.shop.games.instant.request.InstantPlayRequestRepoitory;
import org.orglot.gosloto.app.model.shop.games.instant.request.mq.InstantPlayPublisher;
import org.orglot.gosloto.app.model.shop.games.instant.transfer.mq.TransferBonusGamePrizeMessage;
import org.orglot.gosloto.app.model.shop.games.instant.transfer.mq.TransferBonusGamePrizePublisher;
import org.orglot.gosloto.app.model.utils.SiteSettings;
import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.bonus.games.model.ScalePosition;
import org.orglot.gosloto.bonus.games.model.SessionState;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.orglot.gosloto.bonus.games.repo.UsersSessionsRepository;
import org.orglot.gosloto.bonus.games.repo.redis.UserPuzzleItemRedisRepository;
import org.orglot.gosloto.bonus.games.service.states.GameStatesHandler;
import org.orglot.gosloto.commons.Origin;
import org.orglot.gosloto.components.log.LogRepository;
import org.orglot.gosloto.components.log.message.NewBonusGameSessionMessage;
import org.orglot.gosloto.game.games.instant.InstantGameBetData;
import org.orglot.gosloto.payout.client.reactive.PayoutReactiveClient;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import static org.orglot.gosloto.payout.models.grpc.PayoutStatusGrpc.PENDING;

@Slf4j
@Service
@RequiredArgsConstructor
public class BonusGameService {
    private static final List<Game> ACTIVE_GAMES = Arrays.stream(Game.values()).filter(Game::isActive).toList();

    private final SiteSettings siteSettings;
    private final ScalePositionService scalePositionService;
    private final UsersSessionsRepository usersSessionsRepository;
    private final UserSessionService userSessionService;
    private final InstantPlayRequestRepoitory instantPlayRequestRepoitory;
    private final InstantPlayPublisher instantPlayPublisher;
    private final TicketServiceClient ticketService;
    private final TransferBonusGamePrizePublisher transferBonusGamePrizePublisher;
    private final UserPuzzleItemRedisRepository userPuzzleItemRedisRepository;
    private final PayoutReactiveClient payoutClient;
    private final LogRepository logRepository;
    private final PurchaseService purchaseService;
    private final List<GameStatesHandler> gameStatesHandlers;
    private final BetDataService betDataService;

    @Deprecated
    public List<String> getAvailableBonusGames() {
        return ACTIVE_GAMES.stream().map(Enum::name).toList();
    }

    public List<Game> getActiveBonusGames() {
        return ACTIVE_GAMES;
    }

    /**
     * Получение активной сессии пользователя по типу игры,
     * в случае ее отсутствия - всех возможных ставок игры (режимов, доступных пазлов и т.п.)
     *
     * @param gameType - название игры
     * @param userId - идентификатор пользователя
     * @return UUID активной сессии или возможные ставки игры
     */
    public BonusGameConfigOrUserSession getBonusGameConfigOrSessionUUID(@NonNull String gameType, long userId) {
        var game = Game.valueOf(gameType);
        UserSession userSession = usersSessionsRepository.findByUserIdAndGameTypeAndSessionState(userId, gameType,
                SessionState.START.name());
        if (Objects.isNull(userSession)) {
            return BonusGameConfigOrUserSession.buildWithGameConfig(getGameConfig(game, userId));
        }
        if (!isUserSessionExpired(userSession)) {
            return BonusGameConfigOrUserSession.buildWithSessionUUID(userSession.getUuid());
        }
        usersSessionsRepository.updateSessionState(userSession.getUuid(), SessionState.EXPIRED);
        return BonusGameConfigOrUserSession.buildWithGameConfig(getGameConfig(game, userId));
    }

    /**
     * Временное решение с хэндлерами далее для всех игр будет возвращаться только ModeTypeGameConfig
     * @param gameType
     * @param userId
     * @return возможные ставки игры
     */
    private AbstractGameConfig getGameConfig(Game gameType, Long userId) {
        var handler = gameStatesHandlers.stream()
                .filter(h -> h.supportedGame(gameType))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Game type is not supported" + gameType));
        return handler.getGameConfig(gameType, userId);
    }

    public BonusGameBuyStatus buyGame(BonusGameBuy gameBuy) {
        var gameType = gameBuy.getGameType();
        var price = gameBuy.getPrice();

        var validate = validateGameBuy(gameBuy);
        if (StringUtils.isNotBlank(validate)) {
            return BonusGameBuyStatus.error(validate);
        }
        ScalePositionWithPuzzleItem scaleWithItem = null;
        //TODO старая логика
        if (Objects.nonNull(gameBuy.getNominalID())) {
            scaleWithItem = getScaleWithItem(gameBuy);
            if (scaleWithItem == null) {
                return BonusGameBuyStatus.error("nominal not found");
            }
            if (StringUtils.isBlank(scaleWithItem.getPuzzleItemId())) {
                return BonusGameBuyStatus.error("puzzle item is null");
            }
            var oldSession =
                    usersSessionsRepository.findByUserIdAndPuzzleId(gameBuy.getUserId(), scaleWithItem.getPuzzleItemId());
            if (oldSession != null) {
                return new BonusGameBuyStatus(PurchaseStatus.SUCCESS, oldSession.getUuid());
            }
            price = scaleWithItem.getPrice();
        } else {
            var oldSession = usersSessionsRepository.findByUserIdAndGameTypeAndSessionState(gameBuy.getUserId(),
                    gameType, SessionState.START.name());
            if (oldSession != null) {
                return new BonusGameBuyStatus(PurchaseStatus.SUCCESS, oldSession.getUuid());
            }
        }

        if (siteSettings.isPaymentsDisabled()) {
            log.warn("Payments disabled. gameBuy = {}", gameBuy);
           return BonusGameBuyStatus.error("payments.disabled");
        }

        var consumePointsResponse = purchaseService.consumePoints(gameBuy.getMobile(),
                Game.valueOf(gameType), price);

        if (Objects.nonNull(consumePointsResponse) && Objects.isNull(consumePointsResponse.getCode()) &&
                Objects.isNull(consumePointsResponse.getMessage())) {
            //TODO вынести в общую схему логики BetData
            var bet = betDataService.getBetData(gameBuy.getMode(), price);

            var uuid = userSessionService.createUserSession(gameType, gameBuy.getUserId(), bet,
                    null, consumePointsResponse.getSapTransactionId(),
                    Objects.nonNull(scaleWithItem) ? scaleWithItem.getNominalID() : null,
                    Objects.nonNull(scaleWithItem) ? scaleWithItem.getPuzzleItemId() : null);
            logRepository.log(new NewBonusGameSessionMessage(gameType, price, null,
                    NewBonusGameSessionMessage.SessionState.CREATE));
            return new BonusGameBuyStatus(PurchaseStatus.SUCCESS, uuid);
        }
        return BonusGameBuyStatus.error(Objects.nonNull(consumePointsResponse) ? consumePointsResponse.getMessage() : null);
    }

    @Deprecated
    public BonusGameBuyStatus buyStatus(UUID sessionUUID, Long userId) {
        UserSession userSession = userSessionService.findByUUIDAndUserId(sessionUUID, userId);
        if (userSession != null) {
            return new BonusGameBuyStatus(PurchaseStatus.SUCCESS, userSession.getUuid());
        }
        log.error("buyStatus: bad session {}", userSession);
        return BonusGameBuyStatus.error("session not found");
    }

    public BonusGamePlayStatus play(BonusGamePlay gamePlay) {
        var validate = validateGamePlay(gamePlay);
        if (StringUtils.isNotBlank(validate)) {
            return new BonusGamePlayStatus(PurchaseStatus.ERROR, validate);
        }
        UserSession session = usersSessionsRepository.findByUUID(gamePlay.getSessionUUID());
        if (session == null) {
            return new BonusGamePlayStatus(PurchaseStatus.ERROR, "session not found");
        }
        if (session.getTicketId() == null) {
            return new BonusGamePlayStatus(PurchaseStatus.ERROR, "ticket.notfound");
        }
        if (session.getSessionState() == SessionState.COMPLETED) {
            return new BonusGamePlayStatus(PurchaseStatus.SUCCESS, session.getUuid());
        }
        // TODO какая позиция должна быть
        int position = 0;
        InstantPlayRequest request = new InstantPlayRequest();
        request.setTicketId(session.getTicketId());
        request.setStop(false);
        request.setStatus(InstantPlayRequest.Status.PENDING);
        request.setDate(Calendar.getInstance().getTime());
        request.addData(new InstantPlayData(session.getTicketId(), position));
        request.setBonus(true);
        instantPlayRequestRepoitory.save(request);
        instantPlayPublisher.publish(session.getTicketId(), gamePlay.getUserId(), Origin.valueOf(gamePlay.getOrigin()));
        ScalePosition scalePosition = scalePositionService.findById(session.getScalePositionId());
        return new BonusGamePlayStatus(PurchaseStatus.SUCCESS, session.getUuid(), scalePosition.getScale());
    }

    public BonusGamePlayStatus playStatus(@NonNull UUID sessionUUID, @NonNull Long userId) {
        UserSession session = usersSessionsRepository.findByUUID(sessionUUID);
        if (session == null) {
            return new BonusGamePlayStatus(PurchaseStatus.ERROR, "session not found");
        }
        if (!session.getUserId().equals(userId)) {
            return new BonusGamePlayStatus(PurchaseStatus.ERROR, "user");
        }
        if (session.getTicketId() == null) {
            return new BonusGamePlayStatus(PurchaseStatus.ERROR, "ticket.notfound");
        }
        if (session.getSessionState() == SessionState.COMPLETED) {
            return new BonusGamePlayStatus(PurchaseStatus.SUCCESS, session.getPrize(), sessionUUID);
        }
        InstantPlayRequest request = instantPlayRequestRepoitory.get(session.getTicketId());
        if (request == null || InstantPlayRequest.Status.ERROR.equals(request.getStatus())) {
            log.error("get InstantPlayRequest: {}", request);
            ticketService.waitingTicketOperations().invalidate(session.getUserId(), true);
            return new BonusGamePlayStatus(PurchaseStatus.ERROR, "request is null or status error");
        }
        TicketDTO ticket = ticketService.ticketOperations().findByUserIdAndTicketId(userId, session.getTicketId(), true);
        if (ticket == null) {
            return new BonusGamePlayStatus(PurchaseStatus.ERROR, "ticket is null");
        }

        if (InstantPlayRequest.Status.PENDING.equals(request.getStatus())) {
            if (request.isStale()) {
                instantPlayRequestRepoitory.delete(request);
                return new BonusGamePlayStatus(PurchaseStatus.ERROR, "request status pending");
            }
            return new BonusGamePlayStatus(PurchaseStatus.IN_PROGRESS, sessionUUID);
        }
        instantPlayRequestRepoitory.delete(request);
        return new BonusGamePlayStatus(PurchaseStatus.SUCCESS, getTicketPrize(ticket), sessionUUID);
    }

    public boolean endBonusGame(BonusGameEnd bonusGameEnd) {
        log.info("endBonusGame: bonusGameEnd={}", bonusGameEnd);
        UserSession session = usersSessionsRepository.findByUUID(bonusGameEnd.getSessionUUID());
        if (session == null) {
            return false;
        }
        if (session.getSessionState() == SessionState.COMPLETED) {
            return true;
        }
        TicketDTO ticket = ticketService.ticketOperations().findByUserIdAndTicketId(session.getUserId(), session.getTicketId(), true);
        if (ticket != null) {
            Integer prize = getTicketPrize(ticket);
            usersSessionsRepository.endUserSession(session.getUuid(), prize);
            if (prize > 0) {
                transferBonusGamePrizePublisher.publish(new TransferBonusGamePrizeMessage(bonusGameEnd.getUserId(), session.getTicketId(),
                        Origin.valueOf(bonusGameEnd.getOrigin()), bonusGameEnd.getMobile()));
                logRepository.log(new NewBonusGameSessionMessage(session.getGameType(),
                        null, prize, NewBonusGameSessionMessage.SessionState.COMPLETED));
            }
        }
        return true;
    }

    public BonusGameTransferStatus transferStatus(UUID uuid, Long userId) {
        UserSession session = usersSessionsRepository.findByUUID(uuid);
        if (session == null) {
            return new BonusGameTransferStatus(PurchaseStatus.ERROR, "session not found");
        }
        if (!session.getUserId().equals(userId)) {
            return new BonusGameTransferStatus(PurchaseStatus.ERROR, "user");
        }
        if (session.getTicketId() == null) {
            return new BonusGameTransferStatus(PurchaseStatus.ERROR, "ticket.notfound");
        }

        var payout = payoutClient.status(userId, session.getTicketId()).block();

        if (payout != null && payout.getStatus() == PENDING) {
            return new BonusGameTransferStatus(PurchaseStatus.IN_PROGRESS);
        }
        return new BonusGameTransferStatus(PurchaseStatus.SUCCESS);
    }

    private ScalePositionWithPuzzleItem getScaleWithItem(BonusGameBuy gameBuy) {
        var cachedNominal =
                userPuzzleItemRedisRepository.get(gameBuy.getUserId(), Game.valueOf(gameBuy.getGameType()));
        if (cachedNominal != null) {
            return cachedNominal.stream()
                    .filter(sp -> sp.getNominalID().equals(gameBuy.getNominalID()))
                    .findFirst()
                    .orElse(null);
        }
        return null;
    }

    private String validateGameBuy(BonusGameBuy gameBuy) {
        if (gameBuy.getGameType() == null) {
            return "game type required";
        }
        if (gameBuy.getMobile() == null) {
            return "mobile required";
        }
        if (gameBuy.getNominalID() == null && (Objects.isNull(gameBuy.getMode()) || Objects.isNull(gameBuy.getPrice()))) {
            return "mode required";
        }
        if (gameBuy.getUserId() == null) {
            return "user required";
        }
        return null;
    }

    private String validateGamePlay(BonusGamePlay gamePlay) {
        if (gamePlay.getOrigin() == null) {
            return "origin required";
        }
        if (gamePlay.getUserId() == null) {
            return "user required";
        }
        if (gamePlay.getSessionUUID() == null) {
            return "session required";
        }
        return null;
    }

    private Integer getTicketPrize(TicketDTO ticket) {
        InstantGameBetData betData = (InstantGameBetData) ticket.ticketData();
        ticketService.waitingTicketOperations().invalidate(ticket.getUserId(), true);
        return betData.getPrize();
    }

    private boolean isUserSessionExpired(@NonNull UserSession userSession) {
        return LocalDateTime.from(userSession.getCreateDate().toInstant().atZone(ZoneId.systemDefault()))
                .plusDays(30)
                .isBefore(LocalDateTime.now());
    }

}
