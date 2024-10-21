package org.orglot.gosloto.bonus.games.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.BonusGameType;
import org.orglot.gosloto.bonus.games.model.Puzzle;
import org.orglot.gosloto.bonus.games.model.PuzzleItem;
import org.orglot.gosloto.bonus.games.repo.PuzzleItemRepository;
import org.orglot.gosloto.bonus.games.repo.PuzzleRepository;
import org.orglot.gosloto.files.client.files.FilesFeignClient;
import org.orglot.gosloto.files.dto.files.UploadResponse;
import org.orglot.gosloto.files.model.VirtualFileInfo;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class DictionaryService {
    private final FilesFeignClient filesFeignClient;
    private final PuzzleRepository puzzleRepository;
    private final PuzzleItemRepository puzzleItemRepository;

    public Long uploadPuzzle(BonusGameType game, MultipartFile picture) {
        UploadResponse response = filesFeignClient.upload(List.of(picture), true, null, null);
        log.info("response = {}", response);
        VirtualFileInfo fileInfo = filesFeignClient.getFileInfo(response.getUuidMap().get(picture.getOriginalFilename()));
        return puzzleRepository.save(new Puzzle(game, fileInfo.getPublicLink())).block();
    }

    public void uploadPuzzleItems(Long puzzleId, List<MultipartFile> files) {
        UploadResponse response = filesFeignClient.upload(files, true, null, null);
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
            puzzleItemRepository.save(item).subscribe();
        }
    }

}
