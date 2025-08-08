package org.orglot.gosloto.bonus.games.repo;

import org.orglot.gosloto.bonus.games.model.Puzzle;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Repository
public interface PuzzleRepository {

    Mono<Integer> findById(Long id);

    Mono<Puzzle> getPuzzle(Long puzzleId);

    Flux<Puzzle> getPuzzles(Integer page, Integer size, String name, String type, String rarity);

    Mono<Long> save(String name, String url, String gameType, String rarityId, String type, Integer prize);

    Mono<Long> updatePuzzleById(Puzzle puzzle);

    Mono<Integer> update(Long id, String name, String url, String gameType, String rarity, String type, Integer prize);
    
}
