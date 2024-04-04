package org.orglot.gosloto.bonus.games.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.orglot.gosloto.bonus.games.exception.BetParseException;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
public class BetDataService {
    public static final String PRICE = "price";
    public static final String MODE = "mode";

    public static final ObjectMapper mapper = new ObjectMapper();

    public String toJsonBetData(Integer mode, Integer price) {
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

    public Map<String, String> fromJsonBetData(String betData) {
        try {
            log.info("betData {}", betData);
            TypeReference<HashMap<String, String>> typeRef = new TypeReference<HashMap<String, String>>() { };
            return mapper.readValue(betData, typeRef);
        } catch (JsonProcessingException e) {
            log.error("Error when parse bet from json: betdata {}", betData);
            throw new BetParseException();
        }
    }

}
