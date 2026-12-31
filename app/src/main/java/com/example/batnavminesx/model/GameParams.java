package com.example.batnavminesx.model;

import android.content.SharedPreferences;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.Serializable;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

public class GameParams implements Serializable {

    public int gridWidth = 15;
    public int gridHeight = 15;
    public int gridSize = 15;

    public int numMines = 10;
    public int initialReserve = 10;
    public int maxGameDurationSeconds = 300;

    public boolean radar = false;
    public boolean blindMode = false;

    public Map<Integer, Integer> shipFleet = new LinkedHashMap<>();

    public int scoreWater = -1;
    public int scoreHit = 10;
    public int scoreSunk = 25;
    public int scoreMine = -20;
    public int scoreDiscovery = -20;

    public Map<Integer, Integer> scoreSunkByLength = new LinkedHashMap<>();

    public int scoreMineDetected = 5;
    public int scoreMineDetectFailed = 0;

    public boolean replayOnWater = false;
    public boolean replayOnHit = true;
    public boolean replayOnSunk = true;
    public boolean replayOnMine = false;

    public static GameParams createDefault() {
        GameParams p = new GameParams();
        p.shipFleet.put(5, 2);
        p.shipFleet.put(4, 3);
        p.shipFleet.put(3, 4);
        p.shipFleet.put(2, 2);

        p.scoreSunkByLength.put(5, 10);
        p.scoreSunkByLength.put(4, 20);
        p.scoreSunkByLength.put(3, 30);
        p.scoreSunkByLength.put(2, 50);
        return p;
    }

    public int getScoreSunkForLength(int len) {
        if (scoreSunkByLength != null) {
            Integer val = scoreSunkByLength.get(len);
            if (val != null) return val;
        }
        return scoreSunk;
    }

    public JSONObject toJson() throws JSONException {
        JSONObject obj = new JSONObject();
        obj.put("gridWidth", gridWidth);
        obj.put("gridHeight", gridHeight);
        obj.put("gridSize", gridSize);
        obj.put("numMines", numMines);
        obj.put("initialReserve", initialReserve);
        obj.put("maxGameDurationSeconds", maxGameDurationSeconds);
        obj.put("radar", radar);
        obj.put("blindMode", blindMode);

        obj.put("scoreWater", scoreWater);
        obj.put("scoreHit", scoreHit);
        obj.put("scoreSunk", scoreSunk);
        obj.put("scoreMine", scoreMine);
        obj.put("scoreDiscovery", scoreDiscovery);
        obj.put("scoreMineDetected", scoreMineDetected);
        obj.put("scoreMineDetectFailed", scoreMineDetectFailed);

        obj.put("replayOnWater", replayOnWater);
        obj.put("replayOnHit", replayOnHit);
        obj.put("replayOnSunk", replayOnSunk);
        obj.put("replayOnMine", replayOnMine);

        JSONObject fleetObj = new JSONObject();
        for (Map.Entry<Integer, Integer> entry : shipFleet.entrySet()) {
            fleetObj.put(String.valueOf(entry.getKey()), entry.getValue());
        }
        obj.put("shipFleet", fleetObj);

        JSONObject sunkObj = new JSONObject();
        for (Map.Entry<Integer, Integer> entry : scoreSunkByLength.entrySet()) {
            sunkObj.put(String.valueOf(entry.getKey()), entry.getValue());
        }
        obj.put("scoreSunkByLength", sunkObj);

        return obj;
    }

    public static GameParams fromJson(JSONObject obj) {
        if (obj == null) return createDefault();
        GameParams p = createDefault();
        int rawW = obj.optInt("gridWidth", p.gridWidth);
        int rawH = obj.optInt("gridHeight", p.gridHeight);
        p.gridWidth = (rawW > 0) ? rawW : p.gridWidth;
        p.gridHeight = (rawH > 0) ? rawH : p.gridHeight;
        p.gridSize = Math.max(p.gridWidth, p.gridHeight);

        p.numMines = obj.optInt("numMines", p.numMines);
        p.initialReserve = obj.optInt("initialReserve", p.initialReserve);
        p.maxGameDurationSeconds = obj.optInt("maxGameDurationSeconds", p.maxGameDurationSeconds);
        p.radar = obj.optBoolean("radar", p.radar);
        p.blindMode = obj.optBoolean("blindMode", p.blindMode);

        p.scoreWater = obj.optInt("scoreWater", p.scoreWater);
        p.scoreHit = obj.optInt("scoreHit", p.scoreHit);
        p.scoreSunk = obj.optInt("scoreSunk", p.scoreSunk);
        p.scoreMine = obj.optInt("scoreMine", p.scoreMine);
        p.scoreDiscovery = obj.optInt("scoreDiscovery", p.scoreDiscovery);
        p.scoreMineDetected = obj.optInt("scoreMineDetected", p.scoreMineDetected);
        p.scoreMineDetectFailed = obj.optInt("scoreMineDetectFailed", p.scoreMineDetectFailed);

        p.replayOnWater = obj.optBoolean("replayOnWater", p.replayOnWater);
        p.replayOnHit = obj.optBoolean("replayOnHit", p.replayOnHit);
        p.replayOnSunk = obj.optBoolean("replayOnSunk", p.replayOnSunk);
        p.replayOnMine = obj.optBoolean("replayOnMine", p.replayOnMine);

        JSONObject fleetObj = obj.optJSONObject("shipFleet");
        if (fleetObj != null) {
            p.shipFleet.clear();
            Iterator<String> keys = fleetObj.keys();
            while (keys.hasNext()) {
                String k = keys.next();
                try {
                    p.shipFleet.put(Integer.parseInt(k), fleetObj.getInt(k));
                } catch (Exception ignored) {}
            }
        }

        JSONObject sunkObj = obj.optJSONObject("scoreSunkByLength");
        if (sunkObj != null) {
            p.scoreSunkByLength.clear();
            Iterator<String> keys = sunkObj.keys();
            while (keys.hasNext()) {
                String k = keys.next();
                try {
                    p.scoreSunkByLength.put(Integer.parseInt(k), sunkObj.getInt(k));
                } catch (Exception ignored) {}
            }
        }

        return p;
    }

    public void loadFromPrefs(SharedPreferences prefs) {
        int oldGridSize = prefs.getInt("gridSize", 15);
        int rawW = prefs.getInt("gridWidth", oldGridSize);
        int rawH = prefs.getInt("gridHeight", oldGridSize);
        gridWidth = (rawW > 0) ? rawW : 15;
        gridHeight = (rawH > 0) ? rawH : 15;
        gridSize = Math.max(gridWidth, gridHeight);

        numMines = prefs.getInt("numMines", numMines);
        initialReserve = prefs.getInt("initialReserve", initialReserve);
        maxGameDurationSeconds = prefs.getInt("maxGameDurationSeconds", maxGameDurationSeconds);

        radar = prefs.getBoolean("radar", radar);
        blindMode = prefs.getBoolean("blindMode", blindMode);

        scoreWater = prefs.getInt("scoreWater", scoreWater);
        scoreHit = prefs.getInt("scoreHit", scoreHit);
        scoreSunk = prefs.getInt("scoreSunk", scoreSunk);
        scoreMine = prefs.getInt("scoreMine", scoreMine);
        scoreDiscovery = prefs.getInt("scoreDiscovery", scoreDiscovery);

        scoreMineDetected = prefs.getInt("scoreMineDetected", scoreMineDetected);
        scoreMineDetectFailed = prefs.getInt("scoreMineDetectFailed", scoreMineDetectFailed);

        scoreSunkByLength.put(5, prefs.getInt("scoreSunk5", 10));
        scoreSunkByLength.put(4, prefs.getInt("scoreSunk4", 20));
        scoreSunkByLength.put(3, prefs.getInt("scoreSunk3", 30));
        scoreSunkByLength.put(2, prefs.getInt("scoreSunk2", 50));

        replayOnWater = prefs.getBoolean("replayOnWater", replayOnWater);
        replayOnHit = prefs.getBoolean("replayOnHit", replayOnHit);
        replayOnSunk = prefs.getBoolean("replayOnSunk", replayOnSunk);
        replayOnMine = prefs.getBoolean("replayOnMine", replayOnMine);

        Integer def5 = shipFleet.get(5);
        Integer def4 = shipFleet.get(4);
        Integer def3 = shipFleet.get(3);
        Integer def2 = shipFleet.get(2);

        shipFleet.put(5, prefs.getInt("ship5", def5 != null ? def5 : 2));
        shipFleet.put(4, prefs.getInt("ship4", def4 != null ? def4 : 3));
        shipFleet.put(3, prefs.getInt("ship3", def3 != null ? def3 : 4));
        shipFleet.put(2, prefs.getInt("ship2", def2 != null ? def2 : 2));
    }

    public void saveToPrefs(SharedPreferences.Editor editor) {
        Integer s5 = shipFleet.get(5);
        Integer s4 = shipFleet.get(4);
        Integer s3 = shipFleet.get(3);
        Integer s2 = shipFleet.get(2);

        Integer sunk5 = scoreSunkByLength.get(5);
        Integer sunk4 = scoreSunkByLength.get(4);
        Integer sunk3 = scoreSunkByLength.get(3);
        Integer sunk2 = scoreSunkByLength.get(2);

        int safeW = (gridWidth > 0) ? gridWidth : 15;
        int safeH = (gridHeight > 0) ? gridHeight : 15;
        gridWidth = safeW;
        gridHeight = safeH;
        gridSize = Math.max(safeW, safeH);

        editor.putInt("gridWidth", gridWidth)
                .putInt("gridHeight", gridHeight)
                .putInt("gridSize", gridSize)
                .putInt("numMines", numMines)
                .putInt("initialReserve", initialReserve)
                .putInt("maxGameDurationSeconds", maxGameDurationSeconds)
                .putBoolean("radar", radar)
                .putBoolean("blindMode", blindMode)
                .putInt("scoreWater", scoreWater)
                .putInt("scoreHit", scoreHit)
                .putInt("scoreSunk", scoreSunk)
                .putInt("scoreMine", scoreMine)
                .putInt("scoreDiscovery", scoreDiscovery)
                .putInt("scoreMineDetected", scoreMineDetected)
                .putInt("scoreMineDetectFailed", scoreMineDetectFailed)
                .putInt("scoreSunk5", sunk5 != null ? sunk5 : 10)
                .putInt("scoreSunk4", sunk4 != null ? sunk4 : 20)
                .putInt("scoreSunk3", sunk3 != null ? sunk3 : 30)
                .putInt("scoreSunk2", sunk2 != null ? sunk2 : 50)
                .putBoolean("replayOnWater", replayOnWater)
                .putBoolean("replayOnHit", replayOnHit)
                .putBoolean("replayOnSunk", replayOnSunk)
                .putBoolean("replayOnMine", replayOnMine)
                .putInt("ship5", s5 != null ? s5 : 0)
                .putInt("ship4", s4 != null ? s4 : 0)
                .putInt("ship3", s3 != null ? s3 : 0)
                .putInt("ship2", s2 != null ? s2 : 0);
    }
}