package org.orglot.gosloto.bonus.games.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.request.NominalScale;
import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.bonus.games.model.Puzzle;
import org.orglot.gosloto.bonus.games.model.PuzzleItem;
import org.orglot.gosloto.bonus.games.model.ScalePosition;
import org.orglot.gosloto.bonus.games.repo.PuzzleItemRepository;
import org.orglot.gosloto.bonus.games.repo.PuzzleRepository;
import org.orglot.gosloto.files.client.files.FilesFeignClient;
import org.orglot.gosloto.files.dto.files.UploadResponse;
import org.orglot.gosloto.files.model.VirtualFileInfo;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class DictionaryService {
    private final ScalePositionService scalePositionService;
    private final FilesFeignClient filesFeignClient;
    private final PuzzleRepository puzzleRepository;
    private final PuzzleItemRepository puzzleItemRepository;

    public Long uploadPuzzle(Game game, MultipartFile picture) {
        UploadResponse response = filesFeignClient.upload(List.of(picture), true);
        log.info("response = {}", response);
        VirtualFileInfo fileInfo = filesFeignClient.getFileInfo(response.getUuidMap().get(picture.getOriginalFilename()));
        return puzzleRepository.save(new Puzzle(game, fileInfo.getPublicLink()));
    }

    public void uploadPuzzleItems(Long puzzleId, List<MultipartFile> files) {
        UploadResponse response = filesFeignClient.upload(files, true);
        log.info("files size = {}", files.size());
        for (MultipartFile file: files) {
            String fileName = file.getOriginalFilename();
            log.info("fileName = {}", fileName);
            String puzzleItemId = puzzleId.toString().concat("_").concat(fileName.split("\\.")[0]);

            VirtualFileInfo fileInfo = filesFeignClient.getFileInfo(response.getUuidMap().get(fileName));

            PuzzleItem item = new PuzzleItem();
            item.setPuzzleId(puzzleId);
            item.setPuzzleItemId(puzzleItemId);
            item.setUrl(fileInfo.getPublicLink());
            puzzleItemRepository.save(item);
        }
    }

    public void uploadNominalScale(NominalScale nominalScale) {
        Map<String, String> scale = nominalScale.getScale().stream()
                .collect(Collectors.toMap(s -> s.getMark().toString(), s -> s.getPrice().toString()));
        scalePositionService.save(new ScalePosition(nominalScale.getGameType(), nominalScale.getPrice(), scale));
    }
}
