package org.orglot.gosloto.bonus.games.service;

import com.google.common.reflect.TypeToken;
import com.google.gson.Gson;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.orglot.bonus.games.model.request.BonusGameBuy;
import org.orglot.bonus.games.model.request.BonusGameEnd;
import org.orglot.bonus.games.model.request.BonusGamePlay;
import org.orglot.bonus.games.model.response.BonusGame;
import org.orglot.bonus.games.model.response.BonusGameBuyStatus;
import org.orglot.bonus.games.model.response.BonusGameCollection;
import org.orglot.bonus.games.model.response.BonusGameCollectionItem;
import org.orglot.bonus.games.model.response.BonusGamePlayStatus;
import org.orglot.bonus.games.model.response.ScalePositionWithPuzzleItem;
import org.orglot.bonus.games.model.response.Status;
import org.orglot.gosloto.app.model.shop.games.instant.InstantPlayData;
import org.orglot.gosloto.app.model.shop.games.instant.request.InstantPlayRequest;
import org.orglot.gosloto.app.model.shop.games.instant.request.InstantPlayRequestRepoitory;
import org.orglot.gosloto.app.model.shop.games.instant.request.mq.InstantPlayPublisher;
import org.orglot.gosloto.app.model.shop.games.instant.transfer.mq.TransferBonusGamePrizeMessage;
import org.orglot.gosloto.app.model.shop.games.instant.transfer.mq.TransferBonusGamePrizePublisher;
import org.orglot.gosloto.app.model.ticket.TicketService;
import org.orglot.gosloto.app.model.ticket.waiting.WaitingTicketCountClient;
import org.orglot.gosloto.app.model.utils.SiteSettings;
import org.orglot.gosloto.app.model.web.bet.BetRequest;
import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.bonus.games.model.Puzzle;
import org.orglot.gosloto.bonus.games.model.PuzzleItemWithSessionCreateDate;
import org.orglot.gosloto.bonus.games.model.ScalePosition;
import org.orglot.gosloto.bonus.games.model.SessionState;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.orglot.gosloto.bonus.games.model.UserSessionRedis;
import org.orglot.gosloto.bonus.games.repo.PuzzleItemRepository;
import org.orglot.gosloto.bonus.games.repo.PuzzleRepository;
import org.orglot.gosloto.bonus.games.repo.UsersSessionsRepository;
import org.orglot.gosloto.bonus.games.repo.redis.UserPuzzleItemRedisRepository;
import org.orglot.gosloto.bonus.games.repo.redis.UserSessionRedisRepository;
import org.orglot.gosloto.commons.Origin;
import org.orglot.gosloto.game.betdata.BetData;
import org.orglot.gosloto.game.games.instant.InstantGameBetData;
import org.orglot.gosloto.model.invoice.CustomerData;
import org.orglot.gosloto.model.invoice.InvoiceStatus;
import org.orglot.gosloto.model.invoice.Source;
import org.orglot.gosloto.model.invoice.repository.InvoiceRepository;
import org.orglot.gosloto.model.purchase.PaymentServiceAndCategory;
import org.orglot.gosloto.model.purchase.PurchaseServiceType;
import org.orglot.gosloto.model.ticket.Ticket;
import org.orglot.gosloto.model.ticket.TicketId;
import org.orglot.gosloto.purchase.client.PurchaseClient;
import org.orglot.gosloto.purchase.models.invoice.request.InvoiceRequestMessage;
import org.orglot.gosloto.purchase.models.invoice.request.InvoiceRequestStatus;
import org.springframework.stereotype.Service;

import java.lang.reflect.Type;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class BonusGameService {
    private static final List<String> GAMES = Arrays.stream(Game.values()).map(Enum::name).toList();

    private final PurchaseClient purchaseClient;
    private final SiteSettings siteSettings;
    private final ScalePositionService scalePositionService;
    private final UsersSessionsRepository usersSessionsRepository;
    private final UserSessionService userSessionService;
    private final Gson gson = new Gson();
    private final InstantPlayRequestRepoitory instantPlayRequestRepoitory;
    private final InstantPlayPublisher instantPlayPublisher;
    private final TicketService ticketService;
    private final WaitingTicketCountClient waitingTicketCountClient;
    private final PuzzleItemRepository puzzleItemRepository;
    private final TransferBonusGamePrizePublisher transferBonusGamePrizePublisher;
    private final PuzzleRepository puzzleRepository;
    private final UserPuzzleItemRedisRepository userPuzzleItemRedisRepository;
    private final UserSessionRedisRepository userSessionRedisRepository;
    private final InvoiceRepository invoiceRepository;
    private final BetDataService betDataService;

    @SuppressWarnings("serial")
    private final Type buyType = new TypeToken<Map<String, Integer>>() {
    }.getType();

    public List<String> getAvailableBonusGames() {
        return GAMES;
    }

    /**
     * Метод для получения информации о бонусной игре для указанного типа игры и идентификатора пользователя.
     * Если существует активная сессия пользователя для указанного типа игры и идентификатора пользователя,
     * и сессия была создана до текущей даты и времени, возвращает объект BonusGame с идентификатором сессии.
     *
     * Если не найдена активная сессия пользователя или сессия была создана после текущей даты и времени,
     * получает позиции шкалы и элементы пазла, связанные с указанным типом игры и идентификатором пользователя,
     * и возвращает объект BonusGame с полученными позициями шкалы и элементами пазла.
     *
     * @param gameType тип игры
     * @param userId   идентификатор пользователя
     * @return объект BonusGame
     */
    public BonusGame getBonusGame(@NonNull String gameType, long userId) {
        Game game = Game.valueOf(gameType);
        UserSession userSession = usersSessionsRepository.findByGameTypeAndSessionState(userId, game, SessionState.START);
        if (Objects.isNull(userSession)) {
            return createSampleBonusGame(gameType, userId);
        }
        if (!isUserSessionExpired(userSession)) {
            return BonusGame.buildBonusGameWithSessionUUID(userSession.getUuid());
        }
        usersSessionsRepository.updateSessionState(userSession.getUuid(), SessionState.EXPIRED);
        return createSampleBonusGame(gameType, userId);
    }

    public BonusGameBuyStatus buyGame(BonusGameBuy gameBuy) {
        var validate = validateGameBuy(gameBuy);
        if (StringUtils.isNotBlank(validate)) {
            return new BonusGameBuyStatus(Status.ERROR, validate);
        }
        var scaleWithItem = getScaleWithItem(gameBuy);
        if (scaleWithItem == null) {
            return new BonusGameBuyStatus(Status.ERROR, "nominal not found");
        }

        var oldSession =
                usersSessionsRepository.findByUserIdAndPuzzleId(gameBuy.getUserId(), scaleWithItem.getPuzzleItemId());
        if (oldSession != null) {
            return new BonusGameBuyStatus(Status.OK, oldSession.getUuid());
        }

        if (siteSettings.isPaymentsDisabled()) {
            log.warn("Payments disabled. gameBuy = {}", gameBuy);
            return new BonusGameBuyStatus(Status.ERROR, "payments.disabled");
        }
        UserSessionRedis userSession = userSessionService.fillRedisSession(gameBuy, scaleWithItem.getPuzzleItemId(),
                scaleWithItem.getNominalID());

        List<BetData> bets = betDataService.getBetData(gameBuy, scaleWithItem.getPrice());
        Map<String, Object> extra = Map.of("v2", true, "bonusGameSessionUuid", userSession.getUuid().toString());
        BetRequest betRequest = BetRequest
                .forBets(Origin.valueOf(gameBuy.getOrigin()), Source.PURCHASE, bets, null, null, extra);
        var registrationRequest = purchaseClient.invoiceRegistrationRequestOps()
                .create(betRequest.getGameId(), gson.toJson(betRequest),
                        CustomerData.idAndMobile(gameBuy.getUserId(), gameBuy.getMobile()),
                        PaymentServiceAndCategory.valueOf(PurchaseServiceType.BONUS), extra);
        if (!registrationRequest.isExisting()) {
            purchaseClient.invoiceRequestPublisherOps()
                    .register(new InvoiceRequestMessage(registrationRequest.getId(), betRequest.isRequiresResservtion()));
        }
        userSession.setRegistrationRequestId(registrationRequest.getId());
        userSessionRedisRepository.save(gameBuy.getUserId(), userSession.getUuid(), userSession);

        return new BonusGameBuyStatus(Status.OK, userSession.getUuid());
    }

    public BonusGameBuyStatus buyStatus(UUID sessionUUID, Long userId) {
        UserSessionRedis redisSession = userSessionRedisRepository.get(userId, sessionUUID);

        if (redisSession == null) {
            return new BonusGameBuyStatus(Status.ERROR, "session not found");
        }
        if (!redisSession.getUserId().equals(userId)) {
            return new BonusGameBuyStatus(Status.ERROR, "user required");
        }
        UserSession userSession = userSessionService.findByUUID(redisSession.getUuid());
        if (userSession != null && userSession.getTicketId() != null) {
            return new BonusGameBuyStatus(Status.OK, redisSession.getUuid());
        }
        if (redisSession.getInvoiceId() != null) {
            return getByInvoice(redisSession);
        } else if (redisSession.getRegistrationRequestId() != null) {
            return getBuyStatusByReg(redisSession);
        } else {
            log.error("buyStatus: bad session {}", redisSession);
            return new BonusGameBuyStatus(Status.ERROR, "session not found");
        }
    }

    public BonusGamePlayStatus play(BonusGamePlay gamePlay) {
        var validate = validateGamePlay(gamePlay);
        if (StringUtils.isNotBlank(validate)) {
            return new BonusGamePlayStatus(Status.ERROR, validate);
        }
        UserSession session = usersSessionsRepository.findByUUID(gamePlay.getSessionUUID());
        if (session == null) {
            return new BonusGamePlayStatus(Status.ERROR, "session not found");
        }
        if (session.getTicketId() == null) {
            return new BonusGamePlayStatus(Status.ERROR, "ticket.notfound");
        }
        if (session.getSessionState() == SessionState.COMPLETED) {
            return new BonusGamePlayStatus(Status.OK, session.getUuid());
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
        return new BonusGamePlayStatus(Status.OK, session.getUuid(), scalePosition.getScale());
    }

    public BonusGamePlayStatus playStatus(@NonNull UUID sessionUUID, @NonNull Long userId) {
        UserSession session = usersSessionsRepository.findByUUID(sessionUUID);
        if (session == null) {
            return new BonusGamePlayStatus(Status.ERROR, "session not found");
        }
        if (!session.getUserId().equals(userId)) {
            return new BonusGamePlayStatus(Status.ERROR, "user");
        }
        if (session.getTicketId() == null) {
            return new BonusGamePlayStatus(Status.ERROR, "ticket.notfound");
        }
        if (session.getSessionState() == SessionState.COMPLETED) {
            return new BonusGamePlayStatus(Status.OK, session.getPrize(), sessionUUID);
        }
        InstantPlayRequest request = instantPlayRequestRepoitory.get(session.getTicketId());
        if (request == null || InstantPlayRequest.Status.ERROR.equals(request.getStatus())) {
            waitingTicketCountClient.invalidate(session.getUserId(), true);
            return new BonusGamePlayStatus(Status.ERROR, "error");
        }
        Ticket ticket = ticketService.getTicket(TicketId.of(session.getTicketId(), session.getUserId(), true));
        if (ticket == null) {
            return new BonusGamePlayStatus(Status.ERROR, "error");
        }

        if (InstantPlayRequest.Status.PENDING.equals(request.getStatus())) {
            if (request.isStale()) {
                instantPlayRequestRepoitory.delete(request);
                return new BonusGamePlayStatus(Status.ERROR, "error");
            }
            return new BonusGamePlayStatus(Status.PENDING, sessionUUID);
        }
        instantPlayRequestRepoitory.delete(request);
        return new BonusGamePlayStatus(Status.OK, getTicketPrize(ticket), sessionUUID);
    }

    public boolean endBonusGame(BonusGameEnd bonusGameEnd) {
        log.info("endBonusGame: bonusGameEnd={}", bonusGameEnd);
        UserSession session = usersSessionsRepository.findByUUID(bonusGameEnd.getSessionUUID());
        if (session == null) {
            return false;
        }
        Ticket ticket = ticketService.getTicket(TicketId.of(session.getTicketId(), session.getUserId(), true));
        if (ticket != null) {
            Integer prize = getTicketPrize(ticket);
            usersSessionsRepository.endUserSession(session.getUuid(), prize);
            if (prize > 0) {
                transferBonusGamePrizePublisher.publish(new TransferBonusGamePrizeMessage(bonusGameEnd.getUserId(), session.getTicketId(),
                        Origin.valueOf(bonusGameEnd.getOrigin()), bonusGameEnd.getMobile()));
            }
        }
        return true;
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
        if (gameBuy.getOrigin() == null) {
            return "origin required";
        }
        if (gameBuy.getNominalID() == null) {
            return "nominal id required";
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

    private Integer getTicketPrize(Ticket ticket) {
        InstantGameBetData betData = (InstantGameBetData) ticket.ticketData();
        waitingTicketCountClient.invalidate(ticket.getUserId(), true);
        return betData.getPrize();
    }

    private boolean isUserSessionExpired(@NonNull UserSession userSession) {
        return LocalDateTime.from(userSession.getCreateDate().toInstant().atZone(ZoneId.systemDefault()))
                .plusDays(30)
                .isBefore(LocalDateTime.now());
    }

    private BonusGame createSampleBonusGame(@NonNull String gameType, long userId) {
        var cached = userPuzzleItemRedisRepository.get(userId, Game.valueOf(gameType));
        if (cached != null) {
            return BonusGame.buildBonusGameWithScalePositions(cached);
        }
        var scalePositionsEnrichedPuzzleItem =
                scalePositionService.getScalePositionsEnrichedPuzzleItem(gameType, userId);

        var sortedList = scalePositionsEnrichedPuzzleItem.getScalePositionWithPuzzleItemList()
                .stream()
                .sorted(Comparator.comparingInt(ScalePositionWithPuzzleItem::getPrice))
                .toList();
        return BonusGame.buildBonusGameWithScalePositions(sortedList);
    }

    public List<BonusGameCollection> getUserCollection(Long userId) {
        List<PuzzleItemWithSessionCreateDate> puzzleItems = puzzleItemRepository.findAllPuzzleWithOtherBonusTables();
        Map<Long, List<PuzzleItemWithSessionCreateDate>> map = puzzleItems.stream()
                .collect(Collectors.groupingBy(PuzzleItemWithSessionCreateDate::getPuzzleId));
        Map<Long, Puzzle> dbPuzzles = new HashMap<>();
        //puzzleRepository.findAll().forEach(puzzle -> dbPuzzles.put(puzzle.getId(), puzzle));
        if (map.keySet().size() > 0) {
            puzzleRepository.findByIds(map.keySet()).forEach(puzzle -> dbPuzzles.put(puzzle.getId(), puzzle));
        }
        List<BonusGameCollection> list = map.entrySet().stream().map(entry -> {
                    BonusGameCollection collection = new BonusGameCollection();
                    collection.setCreateDate(getCreationDate(entry.getValue()));
                    collection.setPuzzleItems(entry.getValue().stream()
                            .filter(item -> item.getUserId().equals(userId) &&
                                    List.of(SessionState.COMPLETED, SessionState.EXPIRED)
                                            .contains(item.getSessionState()))
                            .map(item -> new BonusGameCollectionItem(item.getPuzzleItemId(), item.getUrl()))
                            .sorted(Comparator.comparing(BonusGameCollectionItem::getId))
                            .collect(Collectors.toList()));
                    collection.setPuzzleID(entry.getKey());
                    collection.setPuzzleURL(dbPuzzles.get(entry.getKey()) != null ? dbPuzzles.get(entry.getKey()).getUrl() : null);
                    return collection;
                }).sorted(Comparator.comparing(BonusGameCollection::getCreateDate, Comparator.nullsLast(Comparator.naturalOrder())))
                .collect(Collectors.toList());

        return list;
    }

    public List<BonusGameCollection> getUserCollection(Long userId) {
        List<PuzzleItemWithSessionCreateDate> puzzleItems = puzzleItemRepository.findAllPuzzleWithOtherBonusTables();
        Map<Long, List<PuzzleItemWithSessionCreateDate>> map = puzzleItems.stream()
                .collect(Collectors.groupingBy(PuzzleItemWithSessionCreateDate::getPuzzleId));
        Map<Long, Puzzle> dbPuzzles = new HashMap<>();
        //puzzleRepository.findAll().forEach(puzzle -> dbPuzzles.put(puzzle.getId(), puzzle));
        if (map.keySet().size() > 0) {
            puzzleRepository.findByIds(map.keySet()).forEach(puzzle -> dbPuzzles.put(puzzle.getId(), puzzle));
        }
        List<BonusGameCollection> list = map.entrySet().stream().map(entry -> {
                    BonusGameCollection collection = new BonusGameCollection();
                    collection.setCreateDate(getCreationDate(entry.getValue()));
                    collection.setPuzzleItems(entry.getValue().stream()
                            .filter(item -> item.getUserId().equals(userId) &&
                                    List.of(SessionState.COMPLETED, SessionState.EXPIRED)
                                            .contains(item.getSessionState()))
                            .map(item -> new BonusGameCollectionItem(item.getPuzzleItemId(), item.getUrl()))
                            .sorted(Comparator.comparing(BonusGameCollectionItem::getId))
                            .collect(Collectors.toList()));
                    collection.setPuzzleID(entry.getKey());
                    collection.setPuzzleURL(dbPuzzles.get(entry.getKey()) != null ? dbPuzzles.get(entry.getKey()).getUrl() : null);
                    return collection;
                }).sorted(Comparator.comparing(BonusGameCollection::getCreateDate, Comparator.nullsLast(Comparator.naturalOrder())))
                .collect(Collectors.toList());

        return list;
    }

    private Date getCreationDate(List<PuzzleItemWithSessionCreateDate> puzzles) {
        return puzzles.stream()
                .filter(p -> Objects.nonNull(p.getSessionCreateDate()))
                .sorted(Comparator.comparing(PuzzleItemWithSessionCreateDate::getSessionCreateDate))
                .map(PuzzleItemWithSessionCreateDate::getSessionCreateDate)
                .findFirst().orElse(null);
    }

    private BonusGameBuyStatus getByInvoice(UserSessionRedis session) {
        var invoice = invoiceRepository.get(session.getInvoiceId());
        if (invoice == null) {
            log.error("onMessage: invoice is null, session={}", session);
            return new BonusGameBuyStatus(Status.ERROR, "invoice not found");
        }
        if (InvoiceStatus.COMPLETE.equals(invoice.getStatus())) {
            return new BonusGameBuyStatus(Status.OK, session.getUuid());
        } else if (InvoiceStatus.ERROR.equals(invoice.getStatus())) {
            return new BonusGameBuyStatus(Status.ERROR, "invoice error");
        } else {
            return new BonusGameBuyStatus(Status.PENDING, session.getUuid());
        }
    }

    private BonusGameBuyStatus getBuyStatusByReg(UserSessionRedis session) {
        var req = purchaseClient.invoiceRegistrationRequestOps()
                .get(session.getRegistrationRequestId(), session.getMobile());
        InvoiceRequestStatus status = req.getStatus();
        if (status == InvoiceRequestStatus.NEW) {
            return new BonusGameBuyStatus(Status.PENDING, session.getUuid());
        } else if (status == InvoiceRequestStatus.OK) {
            session.setInvoiceId(req.getInvoiceId());
            userSessionRedisRepository.save(session.getUserId(), session.getUuid(), session);
            return new BonusGameBuyStatus(Status.PENDING, session.getUuid());
        } else {
            return new BonusGameBuyStatus(Status.ERROR, session.getUuid());
        }
    }
}
