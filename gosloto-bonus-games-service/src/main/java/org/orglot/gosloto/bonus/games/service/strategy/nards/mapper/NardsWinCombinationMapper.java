package org.orglot.gosloto.bonus.games.service.strategy.nards.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;
import org.orglot.gosloto.bonus.games.service.strategy.nards.model.NardsWinCalculateData;
import org.orglot.gosloto.bonus.games.service.strategy.nards.model.NardsWinCombinationCalculateData;

@Mapper
public interface NardsWinCombinationMapper {

  NardsWinCombinationMapper MAPPER = Mappers.getMapper(NardsWinCombinationMapper.class);

  @Mapping(target = "combinationDigitCount", source = "combinationData.prizeSubType.combinationDigitCount")
  @Mapping(target = "extraCombinationDigitCount", source = "combinationData.prizeSubType.extraCombinationDigitCount")
  NardsWinCombinationCalculateData toNardsWinCombinationCalculateData(NardsWinCalculateData data);
}
