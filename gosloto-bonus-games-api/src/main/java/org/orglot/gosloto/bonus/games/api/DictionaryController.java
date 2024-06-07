package org.orglot.gosloto.bonus.games.api;

import lombok.RequiredArgsConstructor;
import org.orglot.bonus.games.model.BonusGameType;
import org.orglot.bonus.games.model.request.NominalScale;
import org.orglot.gosloto.bonus.games.service.DictionaryService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/bonus-games")
public class DictionaryController {
    private final DictionaryService dictionaryService;

    @PostMapping(
            value = "/dictionary/puzzle",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Long> upload(@RequestParam("gameType") BonusGameType game,
                       @RequestPart(value = "picture") MultipartFile picture) {
        return ResponseEntity.ok(dictionaryService.uploadPuzzle(game, picture));
    }

    @PostMapping(
            value = "/dictionary/puzzle-items",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Void> upload(@RequestParam("puzzleID") Long puzzleId,
                                 @RequestPart(value = "pictures") List<MultipartFile> pictures) {
        dictionaryService.uploadPuzzleItems(puzzleId, pictures);
        return ResponseEntity.ok().build();
    }

    @PostMapping(value = "/dictionary/nominal-scale")
    public ResponseEntity<Void> upload(@RequestBody NominalScale nominalScale) {
        dictionaryService.uploadNominalScale(nominalScale);
        return ResponseEntity.ok().build();
    }
}
