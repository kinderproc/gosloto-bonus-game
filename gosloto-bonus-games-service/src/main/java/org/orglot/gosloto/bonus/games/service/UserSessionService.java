package org.orglot.gosloto.bonus.games.service;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.BonusGameType;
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
                                                                       @NonNull BonusGameType gameType,
                                                                       @NonNull List<SessionState> sessionStates) {
        return usersSessionsRepository.findByUserIdAndGameTypeAndSessionStateNot(userId, gameType.name(),
                sessionStates.stream().map(SessionState::name).collect(Collectors.toList()));
    }

    public Mono<UserSession> findByUserIdAndGameTypeAndSessionState(long userId,
                                                                    @NonNull BonusGameType gameType,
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
                                        String puzzleItemId, List<Integer> prize) {
        return usersSessionsRepository.createUserSession(UserSession.builder()
                .uuid(newUUID)
                .gameType(gameType)
                .userId(userId)
                .bet(bet)
                .invoiceId(invoiceId)
                .sapTransactionId(sapTransactionId)
                .puzzleItemId(puzzleItemId)
                .prize(prize)
                .build());
    }

    public Mono<Boolean> updateState(@NotNull UUID uuid, @NotNull SessionState sessionState) {
        return usersSessionsRepository.updateSessionState(uuid, sessionState);
    }

    public Mono<Boolean> updatePuzzleItemId(@NotNull UUID uuid, @NotNull String puzzleItemId) {
        return usersSessionsRepository.updatePuzzleItem(uuid, puzzleItemId);
    }

    public Mono<Boolean> playUserSession(UUID uuid) {
        return usersSessionsRepository.updateSessionState(uuid, SessionState.IN_PROGRESS);
    }

    public Mono<Boolean> endUserSession(UUID uuid, List<Integer> prize) {
        return usersSessionsRepository.updatePrizeAndStateAndCompleteDateByUUID(uuid, prize, SessionState.COMPLETED);
    }

    public Mono<Boolean> endUserSession(UUID uuid) {
        return usersSessionsRepository.updateSessionStateAndCompleteDate(uuid, SessionState.COMPLETED);
    }
}
