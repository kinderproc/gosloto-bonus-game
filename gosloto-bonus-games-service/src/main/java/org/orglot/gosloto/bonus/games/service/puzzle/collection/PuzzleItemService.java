package org.orglot.gosloto.bonus.games.service.puzzle.collection;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.gosloto.bonus.games.model.PuzzleItem;
import org.orglot.gosloto.bonus.games.model.PuzzleItemWithSessionCreateDate;
import org.orglot.gosloto.bonus.games.repo.PuzzleItemRepository;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class PuzzleItemService {
  private final PuzzleItemRepository puzzleItemRepository;

  public Mono<PuzzleItem> getRandomNotUsed(Long userId) {
    return puzzleItemRepository.findRandomByUserNotUsed(userId)
        .onErrorResume(e -> {
          log.error("Error when get random not used puzzle item for user {}, error: ", userId, e);
          return Mono.empty();
        });
  }

  protected Mono<List<PuzzleItemWithSessionCreateDate>> findAllEnrichUser(Long userId, String rarityType) {
    return puzzleItemRepository.findAllEnrichUser(userId, rarityType)
        .collectList()
        .onErrorResume(e -> {
          log.error("Error when findAllEnrichUser {}, error: ", userId, e);
          return Mono.empty();
        });
  }

}
