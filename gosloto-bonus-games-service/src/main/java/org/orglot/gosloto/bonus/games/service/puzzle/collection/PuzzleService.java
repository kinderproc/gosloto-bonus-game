package org.orglot.gosloto.bonus.games.service.puzzle.collection;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.gosloto.bonus.games.model.Puzzle;
import org.orglot.gosloto.bonus.games.repo.PuzzleRepository;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.List;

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

  protected Mono<List<Puzzle>> findAllByUserId(Long userId) {
    return puzzleRepository.findAllByUserId(userId)
        .collectList()
        .onErrorResume(e ->
            Mono.error(new RuntimeException(String.format("Error when find all puzzles %s", userId))));
  }
}
