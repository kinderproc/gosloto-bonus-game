package org.orglot.gosloto.bonus.games.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.experimental.UtilityClass;
import lombok.extern.slf4j.Slf4j;
import org.orglot.gosloto.bonus.games.exception.BetParseException;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@UtilityClass
public class BetDataService {
    public static final TypeReference<HashMap<String, String>> BET_DATA_TYPE_REF = new TypeReference<HashMap<String, String>>() { };

    public static final String PRICE = "price";
    public static final String MODE = "mode";

    public static final ObjectMapper mapper = new ObjectMapper();

    public static String toJsonBetData(Integer mode, Integer price) {
        Map<String, String> bet = new HashMap<>();
        bet.put(MODE, mode.toString());
        bet.put(PRICE, price.toString());
        try {
            return mapper.writeValueAsString(bet);
        } catch (JsonProcessingException e) {
            log.error("Error when parse bet to json: mode {}, price {}", mode, price);
            throw new BetParseException();
        }
    }

    public static <T> T fromJsonBetData(String betData, TypeReference<T> typeRef) {
        try {
            //TypeReference<HashMap<String, String>> typeRef = new TypeReference<HashMap<String, String>>() { };
            return mapper.readValue(betData, typeRef);
        } catch (JsonProcessingException e) {
            log.error("Error when parse bet from json: betdata {}", betData);
            throw new BetParseException();
        }
    }

}
