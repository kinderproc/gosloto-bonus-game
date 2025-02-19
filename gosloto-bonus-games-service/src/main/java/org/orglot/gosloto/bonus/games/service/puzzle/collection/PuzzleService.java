package org.orglot.gosloto.bonus.games.service.puzzle.collection;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.gosloto.bonus.games.model.Puzzle;
import org.orglot.gosloto.bonus.games.repo.PuzzleRepository;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Slf4j
@Service
@RequiredArgsConstructor
public class PuzzleService {

  private final PuzzleRepository puzzleRepository;

  protected Mono<Puzzle> findPuzzleById(Long puzzleId) {
    return puzzleRepository.findById(puzzleId)
        .onErrorResume(e ->
            Mono.error(new RuntimeException(String.format("Error when find puzzle %s", puzzleId))));
  }

  protected Flux<Puzzle> findAllByRarityCollected() {
    return puzzleRepository.findAllByRarityCollected()
        .onErrorResume(e ->
            Mono.error(new RuntimeException(String.format("Error when find puzzles with rarity COLLECTED"))));
  }
}
