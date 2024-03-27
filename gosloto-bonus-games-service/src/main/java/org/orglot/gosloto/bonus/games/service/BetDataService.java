package org.orglot.gosloto.bonus.games.service;

import com.google.gson.Gson;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
public class BetDataService {
    private final Gson gson = new Gson();

    public String getBetData(Integer mode, Integer price) {
        Map<String, String> bet = new HashMap<>();
        bet.put("mode", mode.toString());
        bet.put("price", price.toString());
        return gson.toJson(bet);
    }

}
