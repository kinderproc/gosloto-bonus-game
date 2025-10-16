package org.orglot.gosloto.bonus.games.service;

import lombok.RequiredArgsConstructor;
import org.orglot.bonus.games.model.response.BonusGameBuyStatus;
import org.orglot.bonus.games.model.response.BonusGamePlayStatus;
import org.orglot.bonus.games.model.response.Consumable;
import org.orglot.gosloto.bonus.games.model.ConsumableEntity;
import org.orglot.gosloto.bonus.games.repo.ConsumablesRepository;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.UUID;

/**
 * Сервис с методами получения и обработки расходных материалов
 */
@Service
@RequiredArgsConstructor
public class ConsumablesService {

    private final ConsumablesRepository repository;
    private final BetJsonParser betJsonParser;

    public Mono<ConsumableEntity> findById(UUID id) {
        return repository.findById(id);
    }

    public Flux<ConsumableEntity> findAllByBonusGameType(String gameType) {
        return repository.findAllByBonusGameType(gameType);
    }

    /**
     * Добавляет полный список расходников в статус покупки бонусной игры
     * @param status    статус покупки бонусной игры
     * @param gameType  тип бонусной игры
     * @param used      список использованных расходников
     * @return статус бонусной игры с заполненными списком расходников
     */
    public Mono<BonusGameBuyStatus> fillAllConsumables(BonusGameBuyStatus status, String gameType, List<Consumable> used) {
        return buildFullList(gameType, used)
                .map(fullList -> {
                    status.setConsumables(fullList);
                    return status;
                });
    }

    /**
     * Добавляет полный список расходников в статус бонусной игры
     * @param status    статус бонусной игры
     * @param gameType  тип бонусной игры
     * @param used      список использованных расходников
     * @return статус бонусной игры с заполненными списком расходников
     */
    public Mono<BonusGamePlayStatus> fillAllConsumables(BonusGamePlayStatus status, String gameType, List<Consumable> used) {
        return buildFullList(gameType, used)
                .map(fullList -> {
                    status.setConsumables(fullList);
                    return status;
                });
    }

    /**
     * Возвращает полный список расходников (использованные и не использованные)
     * @param gameType  тип бонусной игры
     * @param used      список использованных расходников
     * @return статус бонусной игры с заполненными списком расходников
     */
    public Mono<List<Consumable>> getAllConsumables(String gameType, List<Consumable> used) {
        return buildFullList(gameType, used);
    }

    /**
     * Возвращает полный список расходников (использованные и не использованные)
     * @param gameType  тип бонусной игры
     * @param bet       строка с json из user_sessions.bet
     * @return статус бонусной игры с заполненными списком расходников
     */
    public Mono<List<Consumable>> getAllConsumables(String gameType, String bet) {
        var used = betJsonParser.parseConsumablesOrEmpty(bet);
        return buildFullList(gameType, used);
    }

    private Mono<List<Consumable>> buildFullList(String gameType, List<Consumable> used) {
        var usedIds = used.stream().map(Consumable::getId).toList();

        return repository.findAllByBonusGameType(gameType)
                .collectList()
                .map(dictionary -> dictionary.stream()
                        .map(entity -> toConsumable(entity, !usedIds.contains(entity.getId())))
                        .toList());
    }

    public Consumable toConsumable(ConsumableEntity e, boolean available) {
        return Consumable.builder()
                .id(e.getId())
                .name(e.getName())
                .price(e.getPrice())
                .weight(e.getWeight())
                .iconUrl(e.getIconUrl())
                .available(available)
                .build();
    }
}
