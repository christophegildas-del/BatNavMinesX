package com.example.batnavminesx.ui.dashboard;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.batnavminesx.GameEngine;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

public class StatsStorage {

    private static final String PREFS_NAME = "batnav_daily_stats";
    private static final String KEY_STATS_JSON = "stats_json";

    private StatsStorage() {
    }

    public static Map<String, GameEngine.DailyStat> load(Context context) {
        Map<String, GameEngine.DailyStat> map = new HashMap<>();
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String raw = prefs.getString(KEY_STATS_JSON, null);
        if (raw == null || raw.isEmpty()) {
            return map;
        }

        try {
            JSONObject root = new JSONObject(raw);
            Iterator<String> keys = root.keys();
            while (keys.hasNext()) {
                String dateKey = keys.next();
                JSONObject obj = root.optJSONObject(dateKey);
                if (obj != null) {
                    GameEngine.DailyStat stat = new GameEngine.DailyStat();
                    stat.shots = obj.optInt("shots", 0);
                    stat.shipsSunk = obj.optInt("shipsSunk", 0);
                    stat.minesHit = obj.optInt("minesHit", 0);
                    stat.totalPoints = obj.optInt("totalPoints", 0);
                    map.put(dateKey, stat);
                }
            }
        } catch (JSONException ignored) {
            // En cas de JSON corrompu, on repart sur une map vide sans planter
        }
        return map;
    }

    public static void save(Context context, Map<String, GameEngine.DailyStat> stats) {
        JSONObject root = new JSONObject();
        try {
            for (Map.Entry<String, GameEngine.DailyStat> entry : stats.entrySet()) {
                GameEngine.DailyStat s = entry.getValue();
                JSONObject obj = new JSONObject();
                obj.put("shots", s.shots);
                obj.put("shipsSunk", s.shipsSunk);
                obj.put("minesHit", s.minesHit);
                obj.put("totalPoints", s.totalPoints);
                root.put(entry.getKey(), obj);
            }
        } catch (JSONException ignored) {
            return;
        }

        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putString(KEY_STATS_JSON, root.toString()).apply();
    }
}