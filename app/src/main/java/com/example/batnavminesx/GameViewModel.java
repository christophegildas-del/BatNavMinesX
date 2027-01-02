package com.example.batnavminesx;

import android.content.Context;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.batnavminesx.bluetooth.BluetoothManagerService;
import com.example.batnavminesx.model.GameParams;
import com.example.batnavminesx.network.FirebaseRoomService;
import com.example.batnavminesx.network.NetworkTransport;
import com.example.batnavminesx.ui.dashboard.StatsStorage;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public class GameViewModel extends ViewModel {
    private static final String TAG = "NET_SYNC";

    private static final String FIREBASE_DB_URL =
            "https://batnavminesx-default-rtdb.europe-west1.firebasedatabase.app";
    private static final String FIREBASE_API_KEY =
            "AIzaSyAoPoyA4KRzcVkZ3RKZfTNaAoXsgDDKNlY";

    public enum TransportMode {
        LOCAL,
        BLUETOOTH,
        FIREBASE
    }

    private final MutableLiveData<Long> configVersion = new MutableLiveData<>(0L);
    private final MutableLiveData<Integer> connectionState = new MutableLiveData<>(NetworkTransport.STATE_NONE);
    private final MutableLiveData<String> connectionError = new MutableLiveData<>(null);
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private GameEngine engine;
    private GameConfig remoteSessionConfig; // En mémoire uniquement (jamais sauvegardé sur disque)
    private long pendingRemoteSeed = -1L;
    private boolean hasPendingRemoteConfig = false;

    private final BluetoothManagerService bluetoothService = new BluetoothManagerService();
    private final FirebaseRoomService firebaseRoomService = new FirebaseRoomService(FIREBASE_DB_URL, FIREBASE_API_KEY);
    private final NetworkTransport bluetoothTransportAdapter;

    private NetworkTransport activeTransport = null;
    private TransportMode transportMode = TransportMode.LOCAL;
    private int localPlayerIndex = -1; // -1 = local, 0 = Hôte (J1), 1 = Client (J2)

    public interface BluetoothUiListener {
        void onStateChanged(int state);
        void onDeviceConnected(String deviceName);
        void onError(String errorMessage);
    }

    private BluetoothUiListener uiListener;

    public GameViewModel() {
        NetworkTransport.Listener sharedTransportListener = new NetworkTransport.Listener() {
            @Override
            public void onStateChanged(int state) {
                Log.d(TAG, "onStateChanged mode=" + transportMode + " state=" + state + " role=" + localPlayerIndex);
                connectionState.postValue(state);

                boolean stillEstablishingRoom = (transportMode == TransportMode.FIREBASE
                        && firebaseRoomService.getCurrentRoomCode() != null);

                if (state == NetworkTransport.STATE_NONE && isRemoteMode() && !stillEstablishingRoom) {
                    transportMode = TransportMode.LOCAL;
                    activeTransport = null;
                    localPlayerIndex = -1;
                    remoteSessionConfig = null;
                    hasPendingRemoteConfig = false;
                    pendingRemoteSeed = -1L;
                }

                mainHandler.post(() -> {
                    if (uiListener != null) {
                        uiListener.onStateChanged(state);
                    }
                    notifyConfigUpdated();
                });
            }

            @Override
            public void onPeerConnected(String peerName) {
                Log.d(TAG, "onPeerConnected mode=" + transportMode + " peer=" + peerName + " role=" + localPlayerIndex);
                if (transportMode == TransportMode.FIREBASE && activeTransport == null) {
                    activeTransport = firebaseRoomService;
                }
                if (localPlayerIndex == 0 && engine != null) {
                    sendConfig(engine.getCurrentSeed());
                }
                mainHandler.post(() -> {
                    if (uiListener != null) {
                        uiListener.onDeviceConnected(peerName);
                    }
                    notifyConfigUpdated();
                });
            }

            @Override
            public void onMessageReceived(String message) {
                mainHandler.post(() -> handleRemoteMessage(message));
            }

            @Override
            public void onError(String errorMessage) {
                Log.e(TAG, "onError mode=" + transportMode + " msg=" + errorMessage);
                connectionError.postValue(errorMessage);
                mainHandler.post(() -> {
                    if (uiListener != null) {
                        uiListener.onError(errorMessage);
                    }
                    notifyConfigUpdated();
                });
            }
        };

        bluetoothTransportAdapter = new NetworkTransport() {
            @Override
            public void setListener(Listener listener) {
                if (listener == null) {
                    bluetoothService.setListener(null);
                    return;
                }
                bluetoothService.setListener(new BluetoothManagerService.BluetoothEventListener() {
                    @Override
                    public void onStateChanged(int state) {
                        listener.onStateChanged(state);
                    }

                    @Override
                    public void onDeviceConnected(String deviceName) {
                        listener.onPeerConnected(deviceName);
                    }

                    @Override
                    public void onMessageReceived(String message) {
                        listener.onMessageReceived(message);
                    }

                    @Override
                    public void onError(String errorMessage) {
                        listener.onError(errorMessage);
                    }
                });
            }

            @Override
            public int getState() {
                return bluetoothService.getState();
            }

            @Override
            public void sendMessage(String message) {
                bluetoothService.sendMessage(message);
            }

            @Override
            public void stop() {
                bluetoothService.stop();
            }
        };

        bluetoothTransportAdapter.setListener(sharedTransportListener);
        firebaseRoomService.setListener(sharedTransportListener);
    }

    // --- Gestion du transport (Local / Bluetooth / Firebase) ---

    public TransportMode getTransportMode() {
        return transportMode;
    }

    public boolean isRemoteMode() {
        return transportMode != TransportMode.LOCAL;
    }

    public boolean isBluetoothMode() {
        return transportMode == TransportMode.BLUETOOTH;
    }

    public boolean isOnlineMode() {
        return transportMode == TransportMode.FIREBASE;
    }

    public void setBluetoothMode(boolean isBt) {
        if (isBt) {
            switchTransport(TransportMode.BLUETOOTH);
        } else if (transportMode == TransportMode.BLUETOOTH) {
            switchTransport(TransportMode.LOCAL);
        }
    }

    public void startOnlineHost(FirebaseRoomService.RoomCreatedCallback callback) {
        switchTransport(TransportMode.FIREBASE);
        activeTransport = firebaseRoomService;
        localPlayerIndex = 0;
        firebaseRoomService.createRoom(callback);
    }

    public void joinOnlineRoom(String roomCode) {
        switchTransport(TransportMode.FIREBASE);
        activeTransport = firebaseRoomService;
        localPlayerIndex = 1;
        firebaseRoomService.joinRoom(roomCode);
    }

    public void disconnectRemote() {
        disconnectRemote(null);
    }

    public void disconnectRemote(Context context) {
        if (isConnected()) {
            sendDisconnect();
        }
        switchTransport(TransportMode.LOCAL);
        if (context != null) {
            reloadGame(context);
        }
    }

    public void sendDisconnect() {
        if (!isConnected()) return;
        try {
            JSONObject obj = new JSONObject();
            obj.put("action", "DISCONNECT");
            activeTransport.sendMessage(obj.toString());
        } catch (JSONException ignored) {}
    }

    public String getCurrentRoomCode() {
        return firebaseRoomService.getCurrentRoomCode();
    }

    private void switchTransport(TransportMode newMode) {
        if (this.transportMode == newMode) return;

        if (activeTransport != null) {
            activeTransport.stop();
        }

        this.transportMode = newMode;
        if (newMode == TransportMode.BLUETOOTH) {
            activeTransport = bluetoothTransportAdapter;
        } else if (newMode == TransportMode.FIREBASE) {
            activeTransport = firebaseRoomService;
        } else {
            activeTransport = null;
            localPlayerIndex = -1;
            remoteSessionConfig = null;
            hasPendingRemoteConfig = false;
            pendingRemoteSeed = -1L;
        }
    }

    private boolean isConnected() {
        return activeTransport != null && activeTransport.getState() == NetworkTransport.STATE_CONNECTED;
    }

    // --- Listeners & LiveData ---

    public void setBluetoothUiListener(BluetoothUiListener listener) {
        this.uiListener = listener;
    }

    public LiveData<Integer> getBluetoothState() {
        return connectionState;
    }

    public LiveData<String> getBluetoothError() {
        return connectionError;
    }

    public BluetoothManagerService getBluetoothService() {
        return bluetoothService;
    }

    public FirebaseRoomService getFirebaseRoomService() {
        return firebaseRoomService;
    }

    public int getLocalPlayerIndex() {
        return isRemoteMode() ? localPlayerIndex : -1;
    }

    public void setLocalPlayerIndex(int index) {
        this.localPlayerIndex = index;
    }

    public LiveData<Long> getConfigVersion() {
        return configVersion;
    }

    // --- Réception des messages réseau ---

    private void handleRemoteMessage(String message) {
        if (message == null || message.trim().isEmpty()) return;
        Log.d(TAG, "RX mode=" + transportMode + " role=" + localPlayerIndex + " raw=" + message);
        try {
            JSONObject obj = new JSONObject(message);
            String action = obj.optString("action", "");

            switch (action) {
                case "CONFIG": {
                    long seed = obj.optLong("seed", System.currentTimeMillis());
                    String p1 = obj.optString("p1", "Joueur 1");
                    String p2 = obj.optString("p2", "Joueur 2");
                    JSONObject paramsObj = obj.optJSONObject("params");
                    JSONArray colorsArr = obj.optJSONArray("colors");
                    applyRemoteConfig(seed, p1, p2, paramsObj, colorsArr);
                    break;
                }

                case "DISCONNECT": {
                    switchTransport(TransportMode.LOCAL);
                    remoteSessionConfig = null;
                    hasPendingRemoteConfig = false;
                    pendingRemoteSeed = -1L;
                    localPlayerIndex = -1;
                    notifyConfigUpdated();
                    break;
                }

                case "START_GAME":
                case "NEW_GAME": {
                    long seed = obj.optLong("seed", System.currentTimeMillis());
                    if (engine != null) {
                        engine.newGame(seed);
                    }
                    notifyConfigUpdated();
                    break;
                }

                case "SHOOT": {
                    int r = obj.optInt("r", -1);
                    int c = obj.optInt("c", -1);
                    if (engine != null && r >= 0 && c >= 0) {
                        engine.shoot(r, c);
                    }
                    notifyConfigUpdated();
                    break;
                }

                case "REPLAY": {
                    if (engine != null) {
                        engine.useReserveToReplay();
                    }
                    notifyConfigUpdated();
                    break;
                }

                case "END_TURN": {
                    if (engine != null) {
                        engine.endTurn();
                    }
                    notifyConfigUpdated();
                    break;
                }

                case "DISCOVERY": {
                    if (engine != null) {
                        engine.executeDiscovery();
                    }
                    notifyConfigUpdated();
                    break;
                }

                case "DETECT_MINE": {
                    int r = obj.optInt("r", -1);
                    int c = obj.optInt("c", -1);
                    if (engine != null && r >= 0 && c >= 0) {
                        engine.detectMine(r, c);
                    }
                    notifyConfigUpdated();
                    break;
                }
            }
        } catch (JSONException e) {
            Log.e(TAG, "RX JSON error: " + e.getMessage(), e);
        }
    }

    private void applyRemoteConfig(long seed, String p1, String p2,
                                   JSONObject paramsObj, JSONArray colorsArr) {
        GameConfig base = (engine != null) ? engine.getConfig() : GameConfig.createDefault();
        GameConfig sessionCfg = new GameConfig();
        sessionCfg.numPlayers = 2;
        sessionCfg.silent = base.silent;
        sessionCfg.trialMode = base.trialMode;
        sessionCfg.showGridAxis = base.showGridAxis;

        if (paramsObj != null) {
            sessionCfg.params = GameParams.fromJson(paramsObj);
        } else {
            base.syncParamsFromFields();
            try {
                sessionCfg.params = GameParams.fromJson(base.params.toJson());
            } catch (JSONException e) {
                sessionCfg.params = GameParams.createDefault();
            }
        }
        sessionCfg.syncFieldsFromParams();

        String safeP1 = (p1 == null || p1.trim().isEmpty()) ? "Joueur 1" : p1.trim();
        String safeP2 = (p2 == null || p2.trim().isEmpty()) ? "Joueur 2" : p2.trim();
        sessionCfg.playerNames = new String[]{safeP1, safeP2};

        if (colorsArr != null && colorsArr.length() >= 2) {
            sessionCfg.playerColors = new int[]{
                    colorsArr.optInt(0, Color.rgb(14, 165, 233)),
                    colorsArr.optInt(1, Color.rgb(220, 38, 38))
            };
        } else if (base.playerColors != null && base.playerColors.length >= 2) {
            sessionCfg.playerColors = new int[]{base.playerColors[0], base.playerColors[1]};
        }

        // Strictement en mémoire pour la session (aucun appel à save())
        this.remoteSessionConfig = sessionCfg;
        this.pendingRemoteSeed = seed;
        this.hasPendingRemoteConfig = true;

        this.engine = new GameEngine(sessionCfg);
        this.engine.newGame(seed);
        notifyConfigUpdated();
    }

    // --- Cycle de vie du moteur ---

    public synchronized GameEngine getEngine(Context context) {
        if (engine == null) {
            GameConfig cfg = (hasPendingRemoteConfig && remoteSessionConfig != null)
                    ? remoteSessionConfig
                    : GameConfig.load(context);
            engine = new GameEngine(cfg);
            engine.loadDailyStats(StatsStorage.load(context));
            if (hasPendingRemoteConfig && pendingRemoteSeed != -1L) {
                engine.newGame(pendingRemoteSeed);
                hasPendingRemoteConfig = false;
                pendingRemoteSeed = -1L;
            }
        }
        return engine;
    }

    public synchronized void reloadGame(Context context) {
        if (isRemoteMode() && localPlayerIndex == 1 && remoteSessionConfig != null) {
            engine = new GameEngine(remoteSessionConfig);
            if (pendingRemoteSeed != -1L) {
                engine.newGame(pendingRemoteSeed);
            }
            notifyConfigUpdated();
            return;
        }

        remoteSessionConfig = null;
        hasPendingRemoteConfig = false;
        pendingRemoteSeed = -1L;

        GameConfig cfg = GameConfig.load(context);
        engine = new GameEngine(cfg);
        engine.loadDailyStats(StatsStorage.load(context));
        notifyConfigUpdated();

        if (isRemoteMode() && localPlayerIndex == 0 && isConnected()) {
            sendConfig(engine.getCurrentSeed());
        }
    }

    // --- Envoi des coups via activeTransport ---

    public void sendShoot(int r, int c) {
        if (!isConnected()) return;
        try {
            JSONObject obj = new JSONObject();
            obj.put("action", "SHOOT");
            obj.put("r", r);
            obj.put("c", c);
            activeTransport.sendMessage(obj.toString());
        } catch (JSONException ignored) {}
    }

    public void sendReplay() {
        if (!isConnected()) return;
        try {
            JSONObject obj = new JSONObject();
            obj.put("action", "REPLAY");
            activeTransport.sendMessage(obj.toString());
        } catch (JSONException ignored) {}
    }

    public void sendEndTurn() {
        if (!isConnected()) return;
        try {
            JSONObject obj = new JSONObject();
            obj.put("action", "END_TURN");
            activeTransport.sendMessage(obj.toString());
        } catch (JSONException ignored) {}
    }

    public void sendDiscovery() {
        if (!isConnected()) return;
        try {
            JSONObject obj = new JSONObject();
            obj.put("action", "DISCOVERY");
            activeTransport.sendMessage(obj.toString());
        } catch (JSONException ignored) {}
    }

    public void sendDetectMine(int r, int c) {
        if (!isConnected()) return;
        try {
            JSONObject obj = new JSONObject();
            obj.put("action", "DETECT_MINE");
            obj.put("r", r);
            obj.put("c", c);
            activeTransport.sendMessage(obj.toString());
        } catch (JSONException ignored) {}
    }

    public void sendNewGame(long seed) {
        if (isRemoteMode() && localPlayerIndex == 0 && isConnected()) {
            sendConfig(seed);
        }
    }

    public void sendConfig(long seed) {
        if (engine == null || !isConnected()) return;
        try {
            GameConfig cfg = engine.getConfig();
            cfg.syncParamsFromFields();
            JSONObject obj = new JSONObject();
            obj.put("action", "CONFIG");
            obj.put("seed", seed);
            obj.put("params", cfg.params.toJson());
            obj.put("p1", (cfg.playerNames != null && cfg.playerNames.length > 0) ? cfg.playerNames[0] : "Joueur 1");
            obj.put("p2", (cfg.playerNames != null && cfg.playerNames.length > 1) ? cfg.playerNames[1] : "Joueur 2");
            JSONArray colorsArr = new JSONArray();
            if (cfg.playerColors != null) {
                for (int col : cfg.playerColors) colorsArr.put(col);
            }
            obj.put("colors", colorsArr);
            activeTransport.sendMessage(obj.toString());

            if (isOnlineMode() && firebaseRoomService != null && getCurrentRoomCode() != null) {
                firebaseRoomService.updateRoomConfig(getCurrentRoomCode(), obj);
            }
        } catch (JSONException ignored) {}
    }

    public void sendStartGame(long seed) {
        if (!isConnected()) return;
        try {
            JSONObject obj = new JSONObject();
            obj.put("action", "START_GAME");
            obj.put("seed", seed);
            activeTransport.sendMessage(obj.toString());
        } catch (JSONException ignored) {}
    }

    public void notifyConfigUpdated() {
        Long current = configVersion.getValue();
        long next = (current == null ? 0L : current) + 1L;
        if (Looper.myLooper() == Looper.getMainLooper()) {
            configVersion.setValue(next);
        } else {
            mainHandler.post(() -> configVersion.setValue(next));
        }
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        bluetoothService.stop();
        firebaseRoomService.stop();
    }
}