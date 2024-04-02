package org.orglot.gosloto.bonus.games.service;

import com.google.gson.Gson;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
public class BetDataService {
    public static final String PRICE = "price";
    public static final String MODE = "mode";

    private final Gson gson = new Gson();

    public String getBetData(Integer mode, Integer price) {
        Map<String, String> bet = new HashMap<>();
        bet.put(MODE, mode.toString());
        bet.put(PRICE, price.toString());
        return gson.toJson(bet);
    }

    public Map<String, String> fromBetData(String betData) {
        return gson.fromJson(betData, Map.class);
    }

}
