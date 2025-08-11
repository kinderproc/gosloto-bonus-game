package org.orglot.gosloto.bonus.games.client.operations.main;

import org.orglot.bonus.games.model.filter.puzzle.PuzzleFilter;
import org.orglot.bonus.games.model.puzzle.Puzzle;
import org.orglot.bonus.games.model.puzzle.PuzzleRequest;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface PuzzleOperations {

  /**
   * Поиск пазлов по фильтру.
   *
   * @param filter фильтр, содержащий условия поиска (строка поиска, тип, редкость и пагинация)
   * @return Flux Puzzle, соответствующих фильтру
   */
  Flux<Puzzle> search(PuzzleFilter filter);

  /**
   * Получить пазл по его идентификатору.
   *
   * @param puzzleId идентификатор пазла
   * @return Mono пазл, или ошибка, если пазл не найден
   */
  Mono<Puzzle> getPuzzle(Long puzzleId);

  /**
   * Сохранить новый пазл.
   *
   * @param request данные пазла
   * @return идентификатор созданного пазла
   */
  Mono<Long> save(PuzzleRequest request);

  /**
   * Обновить данные пазла по идентификатору.
   *
   * @param puzzleId идентификатор пазла
   * @param request  новые данные пазла
   * @return количество обновлённых записей
   */
  Mono<Integer> update(Long puzzleId, PuzzleRequest request);

  /**
   * Обновить пазл целиком по переданному объекту.
   *
   * @param puzzle обновлённый объект пазла
   * @return идентификатор обновлённого пазла
   */
  Mono<Long> updatePuzzleById(Puzzle puzzle);

}
