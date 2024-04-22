package org.orglot.gosloto.bonus.games.service;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.bonus.games.model.SessionState;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.orglot.gosloto.bonus.games.model.UserSessionRedis;
import org.orglot.gosloto.bonus.games.repo.UsersSessionsRepository;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import javax.validation.constraints.NotNull;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserSessionService {
    private final UsersSessionsRepository usersSessionsRepository;

    public Mono<UserSession> findByUUID(UUID uuid) {
        return usersSessionsRepository.findByUUID(uuid);
    }

    public Mono<UserSession> findByUUIDAndUserId(UUID uuid, Long userId) {
        return usersSessionsRepository.findByUUIDAndUserId(uuid, userId);
    }

    public Mono<UserSession> findByUserIdAndGameTypeAndSessionStateNot(long userId,
                                                                       @NonNull Game gameType,
                                                                       @NonNull List<SessionState> sessionStates) {
        return usersSessionsRepository.findByUserIdAndGameTypeAndSessionStateNot(userId, gameType.name(),
                sessionStates.stream().map(SessionState::name).collect(Collectors.toList()));
    }

    public Mono<UserSession> findByUserIdAndPuzzleId(long userId, String puzzleItemId) {
        return usersSessionsRepository.findByUserIdAndPuzzleId(userId, puzzleItemId);
    }

    public Mono<UserSession> findByUserIdAndModeAndPrice(long userId, Integer mode, Integer price) {
        return usersSessionsRepository.findByUserIdAndModeAndPrice(userId, mode, price);
    }

    public Mono<UserSession> findByUserIdAndGameTypeAndSessionState(long userId,
                                                                    @NonNull Game gameType,
                                                                    @NonNull SessionState sessionState) {
        return usersSessionsRepository.findByUserIdAndGameTypeAndSessionState(userId, gameType.name(), sessionState.name());

    }

    public Mono<UUID> createUserSession(UserSessionRedis rs, long ticketId) {
        return Mono.defer(() -> {
            UserSession userSession = new UserSession();
            userSession.setUuid(rs.getUuid());
            userSession.setGameType(rs.getGameType());
            userSession.setUserId(rs.getUserId());
            userSession.setPuzzleItemId(rs.getPuzzleItemId());
            userSession.setScalePositionId(rs.getScalePositionId());
            userSession.setTicketId(ticketId);
            return usersSessionsRepository.createUserSession(userSession);
        });
    }

    public Mono<UUID> createUserSession(UUID newUUID, String gameType, Long userId, String bet, Long invoiceId, String sapTransactionId,
                                  Long scalePositionId, String puzzleItemId) {
        return usersSessionsRepository.createUserSession(UserSession.builder()
                            .uuid(newUUID)
                            .gameType(gameType)
                            .userId(userId)
                            .bet(bet)
                            .invoiceId(invoiceId)
                            .sapTransactionId(sapTransactionId)
                            .puzzleItemId(puzzleItemId)
                            .scalePositionId(scalePositionId)
                    .build());
    }

    public Mono<Boolean> updateState(@NotNull UUID uuid, @NotNull SessionState sessionState) {
        return usersSessionsRepository.updateSessionState(uuid, sessionState);
    }

    public Mono<Boolean> updatePuzzleItemId(@NotNull UUID uuid, @NotNull String puzzleItemId) {
        return usersSessionsRepository.updatePuzzleItem(uuid, puzzleItemId);
    }

    public Mono<Boolean> playUserSession(UUID uuid, Integer prize) {
        return usersSessionsRepository.updatePrizeAndStateByUUID(uuid, prize, SessionState.IN_PROGRESS);
    }

    public Mono<Boolean> endUserSession(UUID uuid, Integer prize) {
        return usersSessionsRepository.updatePrizeAndStateByUUID(uuid, prize, SessionState.COMPLETED);
    }

    public Mono<Boolean> endUserSession(UUID uuid) {
        return usersSessionsRepository.updateSessionState(uuid, SessionState.COMPLETED);
    }
}
