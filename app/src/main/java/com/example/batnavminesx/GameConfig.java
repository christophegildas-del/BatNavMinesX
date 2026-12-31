package com.example.batnavminesx;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.batnavminesx.model.GameParams;

import java.util.Map;

public class GameConfig {
    private static final String PREFS_NAME = "batnav_config";

    public GameParams params = GameParams.createDefault();

    public int numPlayers = 2;
    public boolean silent = false;
    public boolean trialMode = false;
    public boolean showGridAxis = true;
    public String[] playerNames = {"Joueur 1", "Joueur 2"};
    public int[] playerColors = {
            android.graphics.Color.rgb(14, 165, 233),
            android.graphics.Color.rgb(220, 38, 38)
    };

    public int getGridWidth() { return params.gridWidth; }
    public int getGridHeight() { return params.gridHeight; }
    public int getGridSize() { return params.gridSize; }
    public int getNumMines() { return params.numMines; }
    public int getInitialReserve() { return params.initialReserve; }
    public int getMaxGameDurationSeconds() { return params.maxGameDurationSeconds; }
    public boolean isRadar() { return params.radar; }
    public Map<Integer, Integer> getShipFleet() { return params.shipFleet; }

    public int getScoreWater() { return params.scoreWater; }
    public int getScoreHit() { return params.scoreHit; }
    public int getScoreSunk() { return params.scoreSunk; }
    public int getScoreMine() { return params.scoreMine; }
    public int getScoreDiscovery() { return params.scoreDiscovery; }
    public int getScoreMineDetected() { return params.scoreMineDetected; }
    public int getScoreMineDetectFailed() { return params.scoreMineDetectFailed; }

    public int gridWidth;
    public int gridHeight;
    public int gridSize;
    public int numMines;
    public int initialReserve;
    public int maxGameDurationSeconds;
    public boolean radar;
    public boolean blindMode;
    public Map<Integer, Integer> shipFleet;
    public int scoreWater;
    public int scoreHit;
    public int scoreSunk;
    public int scoreMine;
    public int scoreDiscovery;
    public Map<Integer, Integer> scoreSunkByLength;
    public int scoreMineDetected;
    public int scoreMineDetectFailed;
    public boolean replayOnWater;
    public boolean replayOnHit;
    public boolean replayOnSunk;
    public boolean replayOnMine;

    public static GameConfig createDefault() {
        GameConfig cfg = new GameConfig();
        cfg.params = GameParams.createDefault();
        cfg.syncFieldsFromParams();
        return cfg;
    }

    public void syncFieldsFromParams() {
        if (params == null) {
            params = GameParams.createDefault();
        }
        if (params.gridWidth <= 0) params.gridWidth = 15;
        if (params.gridHeight <= 0) params.gridHeight = 15;
        params.gridSize = Math.max(params.gridWidth, params.gridHeight);

        if (params.radar && params.blindMode) {
            params.blindMode = false;
        }
        this.gridWidth = params.gridWidth;
        this.gridHeight = params.gridHeight;
        this.gridSize = params.gridSize;
        this.numMines = params.numMines;
        this.initialReserve = params.initialReserve;
        this.maxGameDurationSeconds = params.maxGameDurationSeconds;
        this.radar = params.radar;
        this.blindMode = params.blindMode;
        this.shipFleet = params.shipFleet;
        this.scoreWater = params.scoreWater;
        this.scoreHit = params.scoreHit;
        this.scoreSunk = params.scoreSunk;
        this.scoreMine = params.scoreMine;
        this.scoreDiscovery = params.scoreDiscovery;
        this.scoreSunkByLength = params.scoreSunkByLength;
        this.scoreMineDetected = params.scoreMineDetected;
        this.scoreMineDetectFailed = params.scoreMineDetectFailed;
        this.replayOnWater = params.replayOnWater;
        this.replayOnHit = params.replayOnHit;
        this.replayOnSunk = params.replayOnSunk;
        this.replayOnMine = params.replayOnMine;
    }

    public void syncParamsFromFields() {
        if (params == null) {
            params = GameParams.createDefault();
        }
        if (this.radar && this.blindMode) {
            this.blindMode = false;
        }
        int safeW = (this.gridWidth > 0) ? this.gridWidth : params.gridWidth;
        int safeH = (this.gridHeight > 0) ? this.gridHeight : params.gridHeight;
        params.gridWidth = safeW;
        params.gridHeight = safeH;
        params.gridSize = Math.max(safeW, safeH);
        params.numMines = this.numMines;
        params.initialReserve = this.initialReserve;
        params.maxGameDurationSeconds = this.maxGameDurationSeconds;
        params.radar = this.radar;
        params.blindMode = this.blindMode;
        if (this.shipFleet != null) {
            params.shipFleet = this.shipFleet;
        }
        params.scoreWater = this.scoreWater;
        params.scoreHit = this.scoreHit;
        params.scoreSunk = this.scoreSunk;
        params.scoreMine = this.scoreMine;
        params.scoreDiscovery = this.scoreDiscovery;
        if (this.scoreSunkByLength != null) {
            params.scoreSunkByLength = this.scoreSunkByLength;
        }
        params.scoreMineDetected = this.scoreMineDetected;
        params.scoreMineDetectFailed = this.scoreMineDetectFailed;
        params.replayOnWater = this.replayOnWater;
        params.replayOnHit = this.replayOnHit;
        params.replayOnSunk = this.replayOnSunk;
        params.replayOnMine = this.replayOnMine;
    }

    public int getScoreSunkForLength(int len) {
        return params.getScoreSunkForLength(len);
    }

    public static GameConfig load(Context context) {
        GameConfig cfg = createDefault();
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);

        cfg.params.loadFromPrefs(prefs);

        cfg.numPlayers = prefs.getInt("numPlayers", cfg.numPlayers);
        cfg.silent = prefs.getBoolean("silent", cfg.silent);
        cfg.trialMode = prefs.getBoolean("trialMode", cfg.trialMode);
        cfg.showGridAxis = prefs.getBoolean("showGridAxis", cfg.showGridAxis);
        int c1 = prefs.getInt("color_0", android.graphics.Color.rgb(14, 165, 233));
        int c2 = prefs.getInt("color_1", android.graphics.Color.rgb(220, 38, 38));
        cfg.playerColors = new int[]{c1, c2};

        String p1 = prefs.getString("p1", "Joueur 1");
        String p2 = prefs.getString("p2", "Joueur 2");
        if (cfg.numPlayers == 1) {
            cfg.playerNames = new String[]{p1};
        } else {
            cfg.playerNames = new String[]{p1, p2};
        }

        cfg.syncFieldsFromParams();
        return cfg;
    }

    public void save(Context context) {
        syncParamsFromFields();
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();

        params.saveToPrefs(editor);

        String p1 = (playerNames != null && playerNames.length > 0) ? playerNames[0] : "Joueur 1";
        String p2 = (playerNames != null && playerNames.length > 1) ? playerNames[1] : "Joueur 2";

        editor.putInt("numPlayers", numPlayers)
                .putBoolean("silent", silent)
                .putBoolean("trialMode", trialMode)
                .putBoolean("showGridAxis", showGridAxis)
                .putInt("color_0", playerColors != null && playerColors.length > 0 ? playerColors[0] : android.graphics.Color.rgb(14, 165, 233))
                .putInt("color_1", playerColors != null && playerColors.length > 1 ? playerColors[1] : android.graphics.Color.rgb(220, 38, 38))
                .putString("p1", p1)
                .putString("p2", p2)
                .apply();
    }
}