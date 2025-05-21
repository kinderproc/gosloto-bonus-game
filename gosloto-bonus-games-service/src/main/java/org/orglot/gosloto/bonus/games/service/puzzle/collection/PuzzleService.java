package org.orglot.gosloto.bonus.games.service.puzzle.collection;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.gosloto.bonus.games.repo.PuzzleRepository;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Slf4j
@Service
@RequiredArgsConstructor
public class PuzzleService {

  private final PuzzleRepository puzzleRepository;

  protected Mono<Integer> findPuzzleById(Long puzzleId) {
    return puzzleRepository.findById(puzzleId)
        .switchIfEmpty(Mono.error(new RuntimeException(String.format("Error when find puzzle (empty) %s", puzzleId))))
        .onErrorResume(e ->
            Mono.error(new RuntimeException(String.format("Error when find puzzle %s", puzzleId))));
  }

}
