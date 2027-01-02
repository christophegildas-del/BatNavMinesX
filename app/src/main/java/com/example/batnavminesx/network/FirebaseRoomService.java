package com.example.batnavminesx.network;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class FirebaseRoomService implements NetworkTransport {

    private static final String TAG = "FB_ROOM";
    private static final String CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int ROOM_CODE_LENGTH = 5;
    private static final String AUTH_SIGNUP_URL =
            "https://identitytoolkit.googleapis.com/v1/accounts:signUp?key=";

    private final String databaseBaseUrl;
    private final String apiKey;

    private volatile String idToken = null;
    private volatile long idTokenExpirationTimeMs = 0L;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService writeExecutor = Executors.newSingleThreadExecutor();
    private final SecureRandom secureRandom = new SecureRandom();
    private final Set<String> processedMessageIds = Collections.synchronizedSet(new HashSet<>());

    private Listener listener;
    private volatile int state = STATE_NONE;
    private volatile boolean active = false;
    private volatile String currentRoomCode = null;
    private volatile int localPlayerIndex = -1; // 0 = Hôte, 1 = Invité
    private volatile boolean peerConnectedNotified = false;

    private Thread sseThread;
    private volatile HttpURLConnection activeSseConnection;

    public interface RoomCreatedCallback {
        void onRoomCreated(String roomCode);
    }

    /**
     * @param databaseBaseUrl URL de la base Firebase RTDB, ex:
     *                        "https://batnavminesx-default-rtdb.europe-west1.firebasedatabase.app"
     */
    public FirebaseRoomService(String databaseBaseUrl) {
        this(databaseBaseUrl, null);
    }

    /**
     * @param databaseBaseUrl URL de la base Firebase RTDB
     * @param apiKey Clé API Web Firebase pour l'authentification REST anonyme
     */
    public FirebaseRoomService(String databaseBaseUrl, String apiKey) {
        if (databaseBaseUrl.endsWith("/")) {
            this.databaseBaseUrl = databaseBaseUrl.substring(0, databaseBaseUrl.length() - 1);
        } else {
            this.databaseBaseUrl = databaseBaseUrl;
        }
        this.apiKey = (apiKey != null && !apiKey.trim().isEmpty()) ? apiKey.trim() : null;
    }

    @Override
    public void setListener(Listener listener) {
        this.listener = listener;
    }

    @Override
    public int getState() {
        return state;
    }

    public String getCurrentRoomCode() {
        return currentRoomCode;
    }

    private void setState(int newState) {
        this.state = newState;
        Listener l = this.listener;
        if (l != null) {
            mainHandler.post(() -> l.onStateChanged(newState));
        }
    }

    private void notifyPeerConnected(String label) {
        if (peerConnectedNotified) return;
        peerConnectedNotified = true;
        setState(STATE_CONNECTED);
        Listener l = this.listener;
        if (l != null) {
            mainHandler.post(() -> l.onPeerConnected(label));
        }
    }

    private void notifyError(String message) {
        Listener l = this.listener;
        if (l != null) {
            mainHandler.post(() -> l.onError(message));
        }
    }

    private void notifyMessageReceived(String payload) {
        Listener l = this.listener;
        if (l != null) {
            mainHandler.post(() -> l.onMessageReceived(payload));
        }
    }

    private String generateRoomCode() {
        StringBuilder sb = new StringBuilder(ROOM_CODE_LENGTH);
        for (int i = 0; i < ROOM_CODE_LENGTH; i++) {
            sb.append(CODE_ALPHABET.charAt(secureRandom.nextInt(CODE_ALPHABET.length())));
        }
        return sb.toString();
    }

    /**
     * Effectue une authentification anonyme via l'API REST Google Identity Toolkit
     * si une clé API est configurée et que le jeton actuel est expiré ou inexistant.
     */
    private String ensureAuthenticated() {
        if (apiKey == null) {
            return null; // Pas de clé API fournie : mode non authentifié
        }
        long now = System.currentTimeMillis();
        if (idToken != null && now < idTokenExpirationTimeMs - 60000L) {
            return idToken; // Jeton encore valide (marge de 60s)
        }

        try {
            JSONObject body = new JSONObject();
            body.put("returnSecureToken", true);

            String authUrl = AUTH_SIGNUP_URL + apiKey;
            HttpURLConnection conn = null;
            try {
                URL url = new URL(authUrl);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setDoOutput(true);
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(10000);
                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");

                byte[] bytes = body.toString().getBytes(StandardCharsets.UTF_8);
                try (OutputStream os = conn.getOutputStream()) {
                    os.write(bytes);
                    os.flush();
                }

                int code = conn.getResponseCode();
                if (code >= 200 && code < 300) {
                    InputStream is = conn.getInputStream();
                    BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) {
                        sb.append(line);
                    }
                    JSONObject respJson = new JSONObject(sb.toString());
                    String token = respJson.optString("idToken", null);
                    long expiresInSec = respJson.optLong("expiresIn", 3600);
                    if (token != null) {
                        this.idToken = token;
                        this.idTokenExpirationTimeMs = now + (expiresInSec * 1000L);
                        Log.d(TAG, "Authentification anonyme REST réussie.");
                        return token;
                    }
                } else {
                    Log.w(TAG, "Échec auth REST HTTP " + code);
                }
            } finally {
                if (conn != null) conn.disconnect();
            }
        } catch (Exception e) {
            Log.e(TAG, "Erreur lors de l'authentification REST anonyme", e);
        }
        return idToken;
    }

    /**
     * Construit l'URL complète vers une ressource Realtime Database,
     * en ajoutant le paramètre ?auth=ID_TOKEN si authentifié.
     */
    private String buildUrl(String path) {
        String base = databaseBaseUrl + path;
        String token = ensureAuthenticated();
        if (token != null && !token.isEmpty()) {
            return base.contains("?") ? base + "&auth=" + token : base + "?auth=" + token;
        }
        return base;
    }

    /**
     * Crée une nouvelle salle (Joueur 1 / Hôte) et démarre l'écoute temps réel.
     */
    public void createRoom(RoomCreatedCallback callback) {
        resetConnection(false, false);
        active = true;
        localPlayerIndex = 0;
        peerConnectedNotified = false;
        processedMessageIds.clear();
        setState(STATE_LISTEN);

        writeExecutor.execute(() -> {
            try {
                String code = generateRoomCode();
                JSONObject roomObj = new JSONObject();
                roomObj.put("createdAt", System.currentTimeMillis());
                roomObj.put("hostJoined", true);
                roomObj.put("guestJoined", false);

                String url = buildUrl("/rooms/" + code + ".json");
                int httpCode = sendHttpJson("PUT", url, roomObj.toString());
                if (httpCode < 200 || httpCode >= 300) {
                    setState(STATE_NONE);
                    notifyError("Impossible de créer la salle (HTTP " + httpCode + ").");
                    return;
                }

                currentRoomCode = code;
                if (callback != null) {
                    mainHandler.post(() -> callback.onRoomCreated(code));
                }

                startSseLoop(code);
            } catch (Exception e) {
                Log.e(TAG, "createRoom error", e);
                setState(STATE_NONE);
                notifyError("Erreur réseau lors de la création de salle.");
            }
        });
    }

    /**
     * Rejoint une salle existante par son code (Joueur 2 / Invité).
     */
    public void joinRoom(String rawCode) {
        if (rawCode == null || rawCode.trim().isEmpty()) {
            notifyError("Code de salle invalide.");
            return;
        }
        final String code = rawCode.trim().toUpperCase(Locale.US);

        resetConnection(false, false);
        active = true;
        localPlayerIndex = 1;
        peerConnectedNotified = false;
        processedMessageIds.clear();
        setState(STATE_CONNECTING);

        writeExecutor.execute(() -> {
            try {
                String roomUrl = buildUrl("/rooms/" + code + ".json");
                String existing = getHttpString(roomUrl);
                if (existing == null || existing.trim().equals("null") || existing.trim().isEmpty()) {
                    setState(STATE_NONE);
                    notifyError("Salle introuvable : " + code);
                    return;
                }

                JSONObject patch = new JSONObject();
                patch.put("guestJoined", true);
                int httpCode = sendHttpJson("PATCH", roomUrl, patch.toString());
                if (httpCode < 200 || httpCode >= 300) {
                    setState(STATE_NONE);
                    notifyError("Impossible de rejoindre la salle (HTTP " + httpCode + ").");
                    return;
                }

                currentRoomCode = code;
                notifyPeerConnected("Salle " + code);
                startSseLoop(code);
            } catch (Exception e) {
                Log.e(TAG, "joinRoom error", e);
                setState(STATE_NONE);
                notifyError("Erreur réseau lors de la connexion à la salle.");
            }
        });
    }

    @Override
    public void sendMessage(String message) {
        if (!active || state != STATE_CONNECTED || currentRoomCode == null || message == null) {
            return;
        }
        final String roomCode = currentRoomCode;
        final int senderIdx = localPlayerIndex;

        writeExecutor.execute(() -> {
            try {
                JSONObject wrapper = new JSONObject();
                wrapper.put("sender", senderIdx);
                wrapper.put("payload", message);
                wrapper.put("ts", System.currentTimeMillis());

                String url = buildUrl("/rooms/" + roomCode + "/messages.json");
                int httpCode = sendHttpJson("POST", url, wrapper.toString());
                if (httpCode < 200 || httpCode >= 300) {
                    Log.w(TAG, "sendMessage failed HTTP " + httpCode);
                }
            } catch (Exception e) {
                Log.e(TAG, "sendMessage error", e);
            }
        });
    }

    public void updateRoomConfig(String roomCode, JSONObject configObj) {
        if (roomCode == null || configObj == null) return;
        writeExecutor.execute(() -> {
            try {
                String url = buildUrl("/rooms/" + roomCode + "/config.json");
                int httpCode = sendHttpJson("PUT", url, configObj.toString());
                if (httpCode < 200 || httpCode >= 300) {
                    Log.w(TAG, "updateRoomConfig failed HTTP " + httpCode);
                }
            } catch (Exception e) {
                Log.e(TAG, "updateRoomConfig error", e);
            }
        });
    }

    @Override
    public void stop() {
        resetConnection(true, true);
    }

    private void resetConnection(boolean notifyDisconnectedState, boolean markRoomDisconnected) {
        final String roomCodeToDisconnect = currentRoomCode;
        active = false;
        peerConnectedNotified = false;
        currentRoomCode = null;
        processedMessageIds.clear();

        if (markRoomDisconnected && roomCodeToDisconnect != null) {
            writeExecutor.execute(() -> {
                try {
                    String url = buildUrl("/rooms/" + roomCodeToDisconnect + ".json");
                    JSONObject patch = new JSONObject();
                    patch.put("disconnected", true);
                    sendHttpJson("PATCH", url, patch.toString());
                } catch (Exception ignored) {}
            });
        }

        HttpURLConnection conn = activeSseConnection;
        activeSseConnection = null;
        if (conn != null) {
            try {
                conn.disconnect();
            } catch (Exception ignored) {}
        }

        if (sseThread != null) {
            sseThread.interrupt();
            sseThread = null;
        }

        if (notifyDisconnectedState) {
            setState(STATE_NONE);
        } else {
            this.state = STATE_NONE;
        }
    }

    private void startSseLoop(String roomCode) {
        sseThread = new Thread(() -> {
            int retryDelayMs = 1000;

            while (active && !Thread.currentThread().isInterrupted()) {
                HttpURLConnection conn = null;
                try {
                    String streamUrl = buildUrl("/rooms/" + roomCode + ".json");
                    URL url = new URL(streamUrl);
                    conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("GET");
                    conn.setRequestProperty("Accept", "text/event-stream");
                    conn.setRequestProperty("Cache-Control", "no-cache");
                    conn.setConnectTimeout(15000);
                    conn.setReadTimeout(0); // Flux persistant SSE
                    activeSseConnection = conn;

                    int responseCode = conn.getResponseCode();
                    if (responseCode != HttpURLConnection.HTTP_OK) {
                        throw new IOException("SSE HTTP " + responseCode);
                    }

                    retryDelayMs = 1000;
                    BufferedReader reader = new BufferedReader(
                            new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));

                    String eventType = null;
                    String line;
                    while (active && (line = reader.readLine()) != null) {
                        if (line.startsWith("event:")) {
                            eventType = line.substring(6).trim();
                        } else if (line.startsWith("data:")) {
                            String dataStr = line.substring(5).trim();
                            handleSseEvent(eventType, dataStr, roomCode);
                        }
                    }
                } catch (Exception e) {
                    if (active) {
                        Log.w(TAG, "SSE interrompu, reconnexion dans " + retryDelayMs + "ms", e);
                        try {
                            Thread.sleep(retryDelayMs);
                        } catch (InterruptedException ie) {
                            Thread.currentThread().interrupt();
                            break;
                        }
                        retryDelayMs = Math.min(retryDelayMs * 2, 10000);
                    }
                } finally {
                    if (conn != null) {
                        try {
                            conn.disconnect();
                        } catch (Exception ignored) {}
                    }
                }
            }
        }, "FirebaseSSE-" + roomCode);
        sseThread.setDaemon(true);
        sseThread.start();
    }

    private void handleSseEvent(String eventType, String dataStr, String roomCode) {
        if (eventType == null || "keep-alive".equals(eventType)) return;
        if ("cancel".equals(eventType) || "auth_revoked".equals(eventType)) {
            notifyError("Connexion Firebase interrompue (" + eventType + ").");
            stop();
            return;
        }
        if (!"put".equals(eventType) && !"patch".equals(eventType)) return;

        try {
            JSONObject envelope = new JSONObject(dataStr);
            String path = envelope.optString("path", "/");
            Object data = envelope.opt("data");
            if (data == null || data == JSONObject.NULL) return;

            // 1. Snapshot complet de la salle
            if ("/".equals(path) && data instanceof JSONObject) {
                JSONObject roomObj = (JSONObject) data;
                if (roomObj.optBoolean("disconnected", false)) {
                    notifyError("Salle déconnectée par l'autre joueur.");
                    stop();
                    return;
                }
                if (localPlayerIndex == 0 && roomObj.optBoolean("guestJoined", false)) {
                    notifyPeerConnected("Salle " + roomCode);
                }
                JSONObject configObj = roomObj.optJSONObject("config");
                if (configObj != null && localPlayerIndex == 1) {
                    dispatchConfigObj(configObj);
                }
                JSONObject messagesObj = roomObj.optJSONObject("messages");
                if (messagesObj != null) {
                    dispatchMessagesMap(messagesObj);
                }
                return;
            }

            // 2. Arrivée du Joueur 2, déconnexion ou mise à jour de configuration
            if ("/disconnected".equals(path) && Boolean.TRUE.equals(data)) {
                notifyError("Salle déconnectée par l'autre joueur.");
                stop();
                return;
            }

            if ("/guestJoined".equals(path) && Boolean.TRUE.equals(data)) {
                if (localPlayerIndex == 0) {
                    notifyPeerConnected("Salle " + roomCode);
                }
                return;
            }

            if ("/config".equals(path) && data instanceof JSONObject) {
                if (localPlayerIndex == 1) {
                    dispatchConfigObj((JSONObject) data);
                }
                return;
            }

            // 3. Nouveau message unique : path = "/messages/-Nxxxxx"
            if (path.startsWith("/messages/")) {
                String sub = path.substring("/messages/".length());
                int slashIdx = sub.indexOf('/');
                String msgId = (slashIdx > 0) ? sub.substring(0, slashIdx) : sub;
                if (data instanceof JSONObject) {
                    dispatchSingleMessage(msgId, (JSONObject) data);
                }
                return;
            }

            // 4. Mise à jour groupée sous "/messages"
            if ("/messages".equals(path) && data instanceof JSONObject) {
                dispatchMessagesMap((JSONObject) data);
            }
        } catch (JSONException e) {
            Log.e(TAG, "Erreur parsing SSE: " + dataStr, e);
        }
    }

    private void dispatchConfigObj(JSONObject configObj) {
        if (configObj == null) return;
        try {
            JSONObject msgObj = new JSONObject();
            msgObj.put("action", "CONFIG");
            msgObj.put("seed", configObj.optLong("seed", System.currentTimeMillis()));
            msgObj.put("p1", configObj.optString("p1", "Joueur 1"));
            msgObj.put("p2", configObj.optString("p2", "Joueur 2"));
            if (configObj.has("params")) {
                msgObj.put("params", configObj.get("params"));
            }
            if (configObj.has("colors")) {
                msgObj.put("colors", configObj.get("colors"));
            }
            String msgId = "config_" + configObj.optLong("seed", 0L);
            if (processedMessageIds.add(msgId)) {
                notifyMessageReceived(msgObj.toString());
            }
        } catch (JSONException e) {
            Log.e(TAG, "dispatchConfigObj error", e);
        }
    }

    private void dispatchMessagesMap(JSONObject messagesObj) {
        if (messagesObj == null) return;
        List<Map.Entry<String, JSONObject>> list = new ArrayList<>();
        Iterator<String> keys = messagesObj.keys();
        while (keys.hasNext()) {
            String key = keys.next();
            JSONObject item = messagesObj.optJSONObject(key);
            if (item != null) {
                list.add(new AbstractMap.SimpleEntry<>(key, item));
            }
        }
        list.sort((e1, e2) -> {
            long ts1 = e1.getValue().optLong("ts", 0L);
            long ts2 = e2.getValue().optLong("ts", 0L);
            if (ts1 != ts2) {
                return Long.compare(ts1, ts2);
            }
            return e1.getKey().compareTo(e2.getKey());
        });
        for (Map.Entry<String, JSONObject> entry : list) {
            dispatchSingleMessage(entry.getKey(), entry.getValue());
        }
    }

    private void dispatchSingleMessage(String msgId, JSONObject msgObj) {
        if (msgId == null || msgId.isEmpty() || !processedMessageIds.add(msgId)) {
            return;
        }
        int sender = msgObj.optInt("sender", -1);
        if (sender == localPlayerIndex) {
            return; // Ignorer son propre écho
        }
        String payload = msgObj.optString("payload", "");
        if (!payload.isEmpty()) {
            notifyMessageReceived(payload);
        }
    }

    private int sendHttpJson(String method, String urlString, String jsonBody) throws IOException {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlString);
            conn = (HttpURLConnection) url.openConnection();
            // Android API 24+ gère PATCH via X-HTTP-Method-Override si besoin
            if ("PATCH".equals(method)) {
                conn.setRequestMethod("POST");
                conn.setRequestProperty("X-HTTP-Method-Override", "PATCH");
            } else {
                conn.setRequestMethod(method);
            }
            conn.setDoOutput(true);
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(10000);
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");

            byte[] bytes = jsonBody.getBytes(StandardCharsets.UTF_8);
            try (OutputStream os = conn.getOutputStream()) {
                os.write(bytes);
                os.flush();
            }
            return conn.getResponseCode();
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private String getHttpString(String urlString) throws IOException {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlString);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(10000);

            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) return null;

            InputStream is = conn.getInputStream();
            BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            return sb.toString();
        } finally {
            if (conn != null) conn.disconnect();
        }
    }
}
