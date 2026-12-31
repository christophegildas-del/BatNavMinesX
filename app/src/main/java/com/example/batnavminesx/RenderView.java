package com.example.batnavminesx;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.Animatable;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.View;
import android.widget.Toast;

import androidx.core.content.ContextCompat;

import com.example.batnavminesx.animation.GameAnimationManager;
import com.example.batnavminesx.audio.SoundManager;
import com.example.batnavminesx.model.Cell;
import com.example.batnavminesx.model.Fire;
import com.example.batnavminesx.model.GameAnimation;
import com.example.batnavminesx.model.GridGeometry;
import com.example.batnavminesx.model.Ship;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class RenderView extends View {

    private GameEngine engine;
    private GameViewModel viewModel;
    private SoundManager soundManager;
    private boolean revealAllForDebug = false;
    private boolean isDetectMineMode = false;
    private boolean playedFinSound = false;
    private GameEngine.ShotResult lastProcessedResult;

    private final android.os.Handler longPressHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private int touchDownRow = -1;
    private int touchDownCol = -1;
    private float touchDownX = 0f;
    private float touchDownY = 0f;
    private boolean isLongPressHandled = false;

    private final Runnable longPressRunnable = new Runnable() {
        @Override
        public void run() {
            if (engine == null || touchDownRow < 0 || touchDownCol < 0) return;
            if (engine.getConfig().numMines <= 0) return; // Désactiver l'appui long si 0 mine
            int localIdx = (viewModel != null) ? viewModel.getLocalPlayerIndex() : -1;
            if (localIdx >= 0 && engine.getCurrentPlayer() != localIdx) {
                return;
            }

            isLongPressHandled = true;
            try {
                performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
            } catch (Exception ignored) {}

            GameEngine.ShotResult res = engine.detectMine(touchDownRow, touchDownCol);
            if (res != null && res.outcome != GameEngine.Outcome.ALREADY_REVEALED) {
                saveStats();
                if (viewModel != null) viewModel.sendDetectMine(touchDownRow, touchDownCol);
            }
            invalidate();
        }
    };

    private Drawable[][] gridFlammeDrawables;
    private final GameAnimationManager animationManager = new GameAnimationManager();
    private boolean isRotatedLandscape = false;

    private final Paint countTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint trophyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint btnDisabledPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public interface OnOpenOptionsListener {
        void onOpenGameOptions();
    }
    private OnOpenOptionsListener optionsClickListener;

    public void setOnOpenOptionsListener(OnOpenOptionsListener listener) {
        this.optionsClickListener = listener;
    }

    private final RectF btnReplay = new RectF();
    private final RectF btnEndTurn = new RectF();
    private final RectF btnDiscovery = new RectF();
    private final RectF btnDetectMine = new RectF();
    private final RectF btnReset = new RectF();
    private final RectF btnDebug = new RectF();
    private final RectF btnGear = new RectF();
    private final RectF headerCardRect = new RectF();

    private final Paint bgPaint = new Paint();
    private final Paint headerBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint headerBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint titlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint subtitlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint statusPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Paint boxBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint boxBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint boxLabelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint boxValuePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF boxRect = new RectF();

    private final Paint waterHiddenPaint = new Paint();
    private final Paint waterRevealedPaint = new Paint();
    private final Paint gridLinePaint = new Paint();
    private final Paint shipPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint minePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mineSpikePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint btnPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint btnAccentPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint btnBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Paint btnMarineFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint btnMarineBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint btnMarineTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final RectF consoleRect = new RectF();
    private final RectF nameplateRect = new RectF();
    private final Paint consoleBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint consoleBezelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint lightOverlayPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint teakSeamPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint nameplateFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint nameplateBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint nameplateTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint instrumentSymbolPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Paint charredRedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hitMarkerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint blindModeWaterPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final android.graphics.Path flagPath = new android.graphics.Path();
    private final Paint flagPolePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint flagFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint flagBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Paint sandPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sandBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sandRivetPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sandRivetBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sandRivetHighlightPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sandFoamPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final RectF tempRect = new RectF();
    private final RectF sandRect = new RectF();
    private final android.graphics.Path clipPath = new android.graphics.Path();
    private final Map<String, Drawable> shipGifCache = new HashMap<>();
    private Drawable oceanDrawable;

    private float cellSize;
    private float offsetX;
    private float offsetY;

    private int lastObservedPlayer = -1;
    private long turnChangeAnimStartTime = -1L;

    private final Runnable tickerRunnable = new Runnable() {
        @Override
        public void run() {
            if (engine != null) {
                if (!engine.isGameOver()) {
                    engine.updateTimers();
                }
                invalidate();
                postDelayed(this, 300);
            }
        }
    };

    public RenderView(Context context) {
        super(context);
        init();
    }

    public RenderView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        bgPaint.setColor(Color.rgb(13, 27, 42));

        headerBgPaint.setColor(Color.rgb(110, 71, 42)); // Rich teak wood base (#6E472A)
        headerBorderPaint.setColor(Color.rgb(217, 119, 6)); // Polished brass bezel (#D97706)
        headerBorderPaint.setStyle(Paint.Style.STROKE);
        headerBorderPaint.setStrokeWidth(3.5f);

        titlePaint.setColor(Color.WHITE);
        titlePaint.setShadowLayer(4f, 2f, 2f, Color.rgb(124, 45, 18)); // Ombre rouille foncé (#7C2D12)
        titlePaint.setTypeface(android.graphics.Typeface.create(android.graphics.Typeface.SERIF, android.graphics.Typeface.BOLD));

        subtitlePaint.setColor(Color.WHITE);
        subtitlePaint.setShadowLayer(4f, 2f, 2f, Color.rgb(124, 45, 18)); // Ombre rouille foncé (#7C2D12)
        subtitlePaint.setTypeface(android.graphics.Typeface.create(android.graphics.Typeface.SERIF, android.graphics.Typeface.BOLD_ITALIC));

        statusPaint.setColor(Color.WHITE);
        statusPaint.setShadowLayer(4f, 2f, 2f, Color.rgb(124, 45, 18)); // Ombre rouille foncé (#7C2D12)
        statusPaint.setTypeface(android.graphics.Typeface.create(android.graphics.Typeface.SERIF, android.graphics.Typeface.BOLD));

        boxBgPaint.setColor(Color.rgb(15, 23, 42)); // #0F172A
        boxBorderPaint.setColor(Color.rgb(56, 189, 248)); // #38BDF8 cyan border
        boxBorderPaint.setStyle(Paint.Style.STROKE);
        boxBorderPaint.setStrokeWidth(2f);

        boxLabelPaint.setColor(Color.rgb(148, 163, 184)); // #94A3B8
        boxLabelPaint.setTextAlign(Paint.Align.CENTER);
        boxLabelPaint.setFakeBoldText(true);

        boxValuePaint.setColor(Color.rgb(241, 250, 238)); // #F1FAEE
        boxValuePaint.setTextAlign(Paint.Align.CENTER);
        boxValuePaint.setFakeBoldText(true);

        waterHiddenPaint.setColor(Color.argb(190, 15, 23, 42)); // Dark blue fog of war overlay
        waterRevealedPaint.setColor(Color.rgb(65, 90, 119));

        gridLinePaint.setColor(Color.argb(120, 56, 189, 248)); // Lightweight translucent cyan grid
        gridLinePaint.setStrokeWidth(1.5f);
        gridLinePaint.setStyle(Paint.Style.STROKE);

        shipPaint.setColor(Color.rgb(142, 202, 230));

        minePaint.setColor(Color.rgb(230, 57, 70));
        mineSpikePaint.setColor(Color.rgb(241, 250, 238));
        mineSpikePaint.setStrokeWidth(3f);

        textPaint.setColor(Color.WHITE);
        textPaint.setTextSize(32f);

        btnPaint.setColor(Color.rgb(42, 63, 95));
        btnAccentPaint.setColor(Color.rgb(42, 157, 143));
        btnBorderPaint.setColor(Color.rgb(142, 202, 230));
        btnBorderPaint.setStyle(Paint.Style.STROKE);
        btnBorderPaint.setStrokeWidth(3f);

        btnMarineBorderPaint.setStyle(Paint.Style.STROKE);
        btnMarineBorderPaint.setStrokeWidth(3f);

        btnMarineTextPaint.setTextAlign(Paint.Align.CENTER);
        btnMarineTextPaint.setFakeBoldText(true);

        consoleBgPaint.setColor(Color.rgb(110, 71, 42)); // Rich teak wood base (#6E472A)
        consoleBezelPaint.setColor(Color.rgb(217, 119, 6)); // Polished brass bezel (#D97706)
        consoleBezelPaint.setStyle(Paint.Style.STROKE);
        consoleBezelPaint.setStrokeWidth(3.5f);

        teakSeamPaint.setColor(Color.rgb(54, 30, 14)); // Teak wood plank seam line (#361E0E)
        teakSeamPaint.setStrokeWidth(1.5f);

        nameplateBorderPaint.setStyle(Paint.Style.STROKE);
        nameplateBorderPaint.setStrokeWidth(2f);

        nameplateTextPaint.setTextAlign(Paint.Align.CENTER);
        nameplateTextPaint.setFakeBoldText(true);

        instrumentSymbolPaint.setTextAlign(Paint.Align.CENTER);

        countTextPaint.setColor(Color.rgb(241, 250, 238));
        countTextPaint.setTextAlign(Paint.Align.CENTER);
        countTextPaint.setFakeBoldText(true);

        btnDisabledPaint.setColor(Color.rgb(28, 39, 54));

        charredRedPaint.setColor(Color.rgb(127, 29, 29)); // #7F1D1D uniform charred red background
        hitMarkerPaint.setColor(Color.rgb(239, 68, 68)); // Bright red hit marker fallback

        blindModeWaterPaint.setColor(Color.rgb(15, 23, 42)); // Opaque dark slate fill for water cell in Blind Mode
        blindModeWaterPaint.setStyle(Paint.Style.FILL);

        sandPaint.setColor(Color.parseColor("#F5E6CA")); // Couleur sable clair (#F5E6CA)
        sandBorderPaint.setColor(Color.parseColor("#C29B6A")); // Bordure sable doré
        sandBorderPaint.setStyle(Paint.Style.STROKE);
        sandBorderPaint.setStrokeWidth(3.5f);

        sandRivetPaint.setColor(Color.rgb(217, 160, 40)); // Polished brass rivet
        sandRivetPaint.setStyle(Paint.Style.FILL);

        sandRivetBorderPaint.setColor(Color.rgb(120, 75, 20)); // Dark bronze rivet shadow ring
        sandRivetBorderPaint.setStyle(Paint.Style.STROKE);
        sandRivetBorderPaint.setStrokeWidth(2f);

        sandRivetHighlightPaint.setColor(Color.rgb(255, 230, 130)); // 3D brass shine highlight
        sandRivetHighlightPaint.setStyle(Paint.Style.FILL);

        sandFoamPaint.setColor(Color.argb(160, 224, 242, 254)); // Bright sea foam fringe against sand
        sandFoamPaint.setStyle(Paint.Style.STROKE);
        sandFoamPaint.setStrokeWidth(3.5f);

        lightOverlayPaint.setColor(Color.argb(125, 255, 255, 255)); // Voile semi-transparent blanc encore plus clair (#9BFFFFFF)

        flagPolePaint.setColor(Color.rgb(220, 38, 38)); // Piquet rouge (#DC2626)
        flagPolePaint.setStyle(Paint.Style.STROKE);
        flagPolePaint.setStrokeWidth(3.8f); // Plus épais (3.8f)

        flagFillPaint.setColor(Color.rgb(250, 204, 21)); // Drapeau jaune (#FACC15)
        flagFillPaint.setStyle(Paint.Style.FILL);

        flagBorderPaint.setColor(Color.rgb(124, 75, 40)); // Liseré brun (#7C4B28)
        flagBorderPaint.setStyle(Paint.Style.STROKE);
        flagBorderPaint.setStrokeWidth(1.2f);

        soundManager = new SoundManager(getContext());
    }

    private Drawable dashboardBgDrawable;

    private Drawable getDashboardBgDrawable() {
        if (dashboardBgDrawable == null) {
            try {
                dashboardBgDrawable = ContextCompat.getDrawable(getContext(), R.drawable.fond_tableau_bord);
            } catch (Exception ignored) {}
        }
        return dashboardBgDrawable;
    }

    public void setViewModel(GameViewModel viewModel) {
        this.viewModel = viewModel;
    }

    private Drawable getOceanDrawable() {
        if (oceanDrawable == null) {
            try {
                oceanDrawable = ContextCompat.getDrawable(getContext(), R.drawable.ocean);
            } catch (Exception ignored) {
            }
        }
        if (oceanDrawable instanceof Animatable) {
            if (!((Animatable) oceanDrawable).isRunning()) {
                ((Animatable) oceanDrawable).start();
            }
        }
        return oceanDrawable;
    }

    private Drawable createFreshGif(String name) {
        try {
            int resId = getContext().getResources().getIdentifier(name, "drawable", getContext().getPackageName());
            if (resId != 0) {
                Drawable d = ContextCompat.getDrawable(getContext(), resId);
                if (d != null) {
                    if (d instanceof Animatable) {
                        if (!((Animatable) d).isRunning()) {
                            ((Animatable) d).start();
                        }
                    }
                    return d;
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private Drawable getShipGifDrawable(int length, boolean horizontal) {
        String name = "";
        if (length == 5) {
            name = horizontal ? "porte_avions" : "porte_avions_v";
        } else if (length == 4) {
            name = horizontal ? "croiseur" : "croiseur_v";
        } else if (length == 3) {
            name = horizontal ? "sous_marin" : "sous_marin_v";
        } else if (length == 2) {
            name = horizontal ? "torpilleur" : "torpilleur_v";
        }
        if (name.isEmpty()) return null;

        Drawable d = shipGifCache.get(name);
        if (d == null) {
            d = createFreshGif(name);
            if (d != null) shipGifCache.put(name, d);
        }
        return d;
    }

    public void setEngine(GameEngine engine) {
        boolean engineChanged = (this.engine != engine);
        this.engine = engine;
        if (engineChanged) {
            this.lastProcessedResult = (engine != null) ? engine.getLastResult() : null;
            this.animationManager.clear();
            this.playedFinSound = false;

            if (engine != null) {
                int gw = engine.getConfig().gridWidth;
                int gh = engine.getConfig().gridHeight;
                this.gridFlammeDrawables = new Drawable[gh][gw];
            }
        }

        recomputeLayout(getWidth(), getHeight());
        invalidate();
        removeCallbacks(tickerRunnable);
        post(tickerRunnable);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        removeCallbacks(tickerRunnable);
        post(tickerRunnable);
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        removeCallbacks(tickerRunnable);
        if (soundManager != null) {
            soundManager.release();
            soundManager = null;
        }
    }

    @Override
    protected void onVisibilityChanged(View changedView, int visibility) {
        super.onVisibilityChanged(changedView, visibility);
        if (visibility == VISIBLE) {
            removeCallbacks(tickerRunnable);
            post(tickerRunnable);
        } else {
            removeCallbacks(tickerRunnable);
        }
    }

    private int topSystemInset = 0;
    private int bottomSystemInset = 0;

    @Override
    public android.view.WindowInsets onApplyWindowInsets(android.view.WindowInsets insets) {
        android.view.WindowInsets res = super.onApplyWindowInsets(insets);
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            android.graphics.Insets sys = insets.getInsets(android.view.WindowInsets.Type.statusBars()
                    | android.view.WindowInsets.Type.displayCutout());
            topSystemInset = sys.top;
            bottomSystemInset = insets.getInsets(android.view.WindowInsets.Type.navigationBars()).bottom;
        } else {
            topSystemInset = insets.getSystemWindowInsetTop();
            bottomSystemInset = insets.getSystemWindowInsetBottom();
        }
        recomputeLayout(getWidth(), getHeight());
        invalidate();
        return res;
    }

    public void reloadConfig() {
        Context ctx = getContext();
        GameConfig cfg = GameConfig.load(ctx);
        engine = new GameEngine(cfg);
        engine.loadDailyStats(com.example.batnavminesx.StatsStorage.load(ctx));

        int gw = cfg.gridWidth;
        int gh = cfg.gridHeight;
        gridFlammeDrawables = new Drawable[gh][gw];

        revealAllForDebug = false;
        lastProcessedResult = null;
        animationManager.clear();
        playedFinSound = false;

        recomputeLayout(getWidth(), getHeight());
        invalidate();
        removeCallbacks(tickerRunnable);
        post(tickerRunnable);
    }

    public void saveStats() {
        if (engine != null) {
            com.example.batnavminesx.StatsStorage.save(getContext(), engine.getDailyStatsSnapshot());
        }
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }

    private float sp(float value) {
        return value * getResources().getDisplayMetrics().scaledDensity;
    }

    private void recomputeLayout(int w, int h) {
        if (w <= 0 || h <= 0 || engine == null) return;

        float padH = dp(12f);

        float topInset = Math.max(getPaddingTop(), topSystemInset) + dp(12f);
        float bottomInset = Math.max(getPaddingBottom(), bottomSystemInset) + dp(12f);

        titlePaint.setTextSize(sp(22f));
        subtitlePaint.setTextSize(sp(14f));
        statusPaint.setTextSize(sp(13f)); // Taille réduite pour le texte du dernier tir
        textPaint.setTextSize(sp(12f));
        boxLabelPaint.setTextSize(sp(9f));
        boxValuePaint.setTextSize(sp(12f));

        float headerHeight = dp(125f);

        boolean isSolo = (engine != null && engine.getConfig().playerNames != null && engine.getConfig().playerNames.length == 1);

        float btnHeight = dp(50f); // Hauteur pour l'instrument marin + sa plaque ornementée
        float btnGap = dp(6f);
        float footerHeight = isSolo ? (btnHeight + dp(12f)) : (btnHeight * 2f + btnGap + dp(12f));

        boolean isLandscape = (w > h);
        float sidebarW = isLandscape ? Math.min(dp(320f), w * 0.36f) : 0f;

        if (isLandscape) {
            float headerH = headerHeight - dp(6f);
            float availSidebarH = Math.max(1f, (h - bottomInset) - topInset);
            float totalPadding = availSidebarH - headerH - footerHeight;
            float equalSpacing = (totalPadding > 0) ? (totalPadding / 3f) : dp(8f);

            float headerTop = topInset + equalSpacing;
            headerCardRect.set(padH, headerTop, sidebarW - padH, headerTop + headerH);
            float gearSz = dp(32f);
            btnGear.set(headerCardRect.right - gearSz - dp(8f), headerCardRect.top + dp(8f), headerCardRect.right - dp(8f), headerCardRect.top + dp(8f) + gearSz);

            float consoleTop = headerCardRect.bottom + equalSpacing;
            consoleRect.set(padH - dp(4f), consoleTop, sidebarW - padH + dp(4f), consoleTop + footerHeight);
        } else {
            headerCardRect.set(padH, topInset, w - padH, topInset + headerHeight - dp(6f));
            float gearSz = dp(32f);
            btnGear.set(headerCardRect.right - gearSz - dp(8f), headerCardRect.top + dp(8f), headerCardRect.right - dp(8f), headerCardRect.top + dp(8f) + gearSz);

            consoleRect.set(padH - dp(4f), h - bottomInset - footerHeight, w - padH + dp(4f), h - bottomInset + dp(4f));
        }

        int W = engine.getConfig().gridWidth;
        int H = engine.getConfig().gridHeight;

        GridGeometry geom = engine.getBoard().getGrid().getGeometry();
        geom.update(w, h, W, H, topInset, bottomInset, padH, isLandscape ? sidebarW : 0f);

        cellSize = geom.getCellSize();
        offsetX = geom.getOffsetX();
        offsetY = geom.getOffsetY();
        isRotatedLandscape = geom.isRotated();

        if (gridFlammeDrawables == null || gridFlammeDrawables.length != H || gridFlammeDrawables[0].length != W) {
            gridFlammeDrawables = new Drawable[H][W];
        }

        float row1Top, row1Bottom, row2Top, row2Bottom;
        if (isLandscape) {
            float cTop = consoleRect.top + dp(6f);
            row1Top = cTop;
            row1Bottom = row1Top + btnHeight;
            row2Top = isSolo ? row1Top : (row1Bottom + dp(4f));
            row2Bottom = row2Top + btnHeight;
        } else {
            row2Top = h - bottomInset - btnHeight;
            row2Bottom = row2Top + btnHeight;
            row1Top = h - bottomInset - footerHeight + dp(6f);
            row1Bottom = row1Top + btnHeight;
        }
        float maxBoundsW = isLandscape ? Math.min(dp(320f), w * 0.36f) : w;

        boolean hasMines = (engine != null && engine.getConfig().numMines > 0);
        boolean trialMode = (engine != null && engine.getConfig().trialMode);
        boolean blindMode = (engine != null && engine.getConfig().blindMode);

        if (engine != null && engine.isGameOver()) {
            btnReplay.set(0, 0, 0, 0);
            btnEndTurn.set(0, 0, 0, 0);
            btnDiscovery.set(0, 0, 0, 0);
            btnDetectMine.set(0, 0, 0, 0);
            btnDebug.set(0, 0, 0, 0);
            btnReset.set(padH, row2Top, maxBoundsW - padH, row2Bottom);
        } else {
            if (!isSolo) {
                row1Top = isLandscape ? (consoleRect.top + dp(6f)) : (h - bottomInset - footerHeight + dp(6f));
                row1Bottom = row1Top + btnHeight;
                float midX = padH + (maxBoundsW - 2 * padH) / 2f;
                float halfGap = dp(4f);
                btnReplay.set(padH, row1Top, midX - halfGap, row1Bottom);
                btnEndTurn.set(midX + halfGap, row1Top, maxBoundsW - padH, row1Bottom);
            } else {
                btnReplay.set(0, 0, 0, 0);
                btnEndTurn.set(0, 0, 0, 0);
            }

            float row2Width = maxBoundsW - padH * 2f;
            float bGap = dp(4f);

            int activeBtns = 0;
            if (!blindMode) activeBtns++;
            if (hasMines) activeBtns++;
            if (trialMode) activeBtns += 2;

            if (activeBtns <= 0) {
                btnDiscovery.set(0, 0, 0, 0);
                btnDetectMine.set(0, 0, 0, 0);
                btnReset.set(0, 0, 0, 0);
                btnDebug.set(0, 0, 0, 0);
            } else {
                float bWidth = (row2Width - (activeBtns - 1) * bGap) / activeBtns;
                float curLeft = padH;

                if (!blindMode) {
                    btnDiscovery.set(curLeft, row2Top, curLeft + bWidth, row2Bottom);
                    curLeft += bWidth + bGap;
                } else {
                    btnDiscovery.set(0, 0, 0, 0);
                }

                if (hasMines) {
                    btnDetectMine.set(curLeft, row2Top, curLeft + bWidth, row2Bottom);
                    curLeft += bWidth + bGap;
                } else {
                    btnDetectMine.set(0, 0, 0, 0);
                }

                if (trialMode) {
                    btnReset.set(curLeft, row2Top, curLeft + bWidth, row2Bottom);
                    curLeft += bWidth + bGap;
                    btnDebug.set(curLeft, row2Top, maxBoundsW - padH, row2Bottom);
                } else {
                    btnReset.set(0, 0, 0, 0);
                    btnDebug.set(0, 0, 0, 0);
                }
            }
        }

        countTextPaint.setTextSize(Math.max(sp(10f), cellSize * 0.55f));
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        recomputeLayout(w, h);
    }

    @Override
    public void setPadding(int left, int top, int right, int bottom) {
        super.setPadding(left, top, right, bottom);
        recomputeLayout(getWidth(), getHeight());
        invalidate();
    }

    @Override
    public void setPaddingRelative(int start, int top, int end, int bottom) {
        super.setPaddingRelative(start, top, end, bottom);
        recomputeLayout(getWidth(), getHeight());
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {

        super.onDraw(canvas);

        // --- Fond d'écran complet en sable clair ---
        canvas.drawColor(Color.parseColor("#F5E6CA"));

        if (engine == null) return;

        // Check for new shot results to play audio & trigger ephemeral GIF animations
        checkNewShotAudioAndEffects();

        // --- Rendu de l'en-tête (Carte du Joueur Actif / Écran de Victoire) avec fond_tableau_bord.png éclairci ---
        Drawable dashBg = getDashboardBgDrawable();
        if (dashBg != null) {
            dashBg.setBounds((int) headerCardRect.left, (int) headerCardRect.top, (int) headerCardRect.right, (int) headerCardRect.bottom);
            canvas.save();
            clipPath.reset();
            clipPath.addRoundRect(headerCardRect, 16f, 16f, android.graphics.Path.Direction.CW);
            canvas.clipPath(clipPath);
            dashBg.draw(canvas);
            canvas.drawRoundRect(headerCardRect, 16f, 16f, lightOverlayPaint);
            canvas.restore();
        } else {
            canvas.drawRoundRect(headerCardRect, 16f, 16f, headerBgPaint);
        }
        canvas.drawRoundRect(headerCardRect, 16f, 16f, headerBorderPaint);

        // Gear Icon ⚙️ on top right of header
        canvas.drawRoundRect(btnGear, 8f, 8f, boxBgPaint);
        canvas.drawRoundRect(btnGear, 8f, 8f, boxBorderPaint);
        float gX = btnGear.centerX();
        float gY = btnGear.centerY() - (btnMarineTextPaint.descent() + btnMarineTextPaint.ascent()) / 2f;
        btnMarineTextPaint.setTextSize(dp(16f));
        btnMarineTextPaint.setColor(Color.rgb(56, 189, 248));
        canvas.drawText("⚙️", gX, gY, btnMarineTextPaint);

        List<String> lines = engine.getSummaryLines();
        float padX = headerCardRect.left + dp(10f);

        long now = System.currentTimeMillis();

        if (engine.isGameOver()) {
            float cx = headerCardRect.centerX();

            trophyPaint.setTextAlign(Paint.Align.CENTER);
            trophyPaint.setTextSize(sp(34f));

            statusPaint.setTextAlign(Paint.Align.CENTER);
            statusPaint.setColor(Color.WHITE);
            statusPaint.setShadowLayer(4f, 2f, 2f, Color.rgb(124, 45, 18));
            statusPaint.setTextSize(sp(20f));

            titlePaint.setTextAlign(Paint.Align.CENTER);
            titlePaint.setColor(Color.WHITE);
            titlePaint.setShadowLayer(4f, 2f, 2f, Color.rgb(124, 45, 18));
            titlePaint.setTextSize(sp(13f));

            float curY = headerCardRect.top + dp(32f);

            // 1. Coupe 🏆
            canvas.drawText("🏆", cx, curY, trophyPaint);
            curY += trophyPaint.getFontSpacing() * 0.75f;

            // 2. Victoire / Score Final (placé clairement sous la coupe)
            if (lines.size() > 1) {
                String winStr = lines.get(1).replace("🏆 ", "");
                canvas.drawText(winStr, cx, curY, statusPaint);
                curY += statusPaint.getFontSpacing() * 0.85f;
            }

            // 3. Raison ("PARTIE FINIE — ...")
            if (!lines.isEmpty()) {
                canvas.drawText(lines.get(0), cx, curY, titlePaint);
            }
        } else {
            GameConfig cfg = engine.getConfig();
            boolean isSoloPlayer = (cfg.playerNames != null && cfg.playerNames.length == 1);

            // Animation d'agrandissement/rétrécissement du nom du joueur (uniquement en mode multi-joueurs)
            int curP = engine.getCurrentPlayer();
            if (lastObservedPlayer != -1 && curP != lastObservedPlayer) {
                turnChangeAnimStartTime = now;
            }
            lastObservedPlayer = curP;

            float nameScale = 1.0f;
            if (!isSoloPlayer) {
                long animElapsed = now - turnChangeAnimStartTime;
                if (turnChangeAnimStartTime > 0 && animElapsed >= 0 && animElapsed < 1000L) {
                    float progress = animElapsed / 1000f; // 0.0 à 1.0
                    nameScale = 1.0f + 0.38f * (float) Math.abs(Math.sin(progress * 2.0 * Math.PI));
                    postInvalidateOnAnimation();
                }
            }

            // Nom du joueur actif
            titlePaint.setColor(Color.WHITE);
            titlePaint.setShadowLayer(4f, 2f, 2f, Color.rgb(124, 45, 18));
            titlePaint.setFakeBoldText(true);
            titlePaint.setTextAlign(Paint.Align.CENTER);

            float curY = headerCardRect.top + dp(24f); // Petite marge en haut
            if (!lines.isEmpty()) {
                String titleLine = lines.get(0);
                if (titleLine.contains(" (Rejouer")) {
                    int pIdx = titleLine.indexOf(" (Rejouer");
                    String mainName = titleLine.substring(0, pIdx);
                    // Suppression des parenthèses
                    String subChoice = titleLine.substring(pIdx).replace("(", "").replace(")", "").trim();

                    titlePaint.setTextSize(sp(22f) * nameScale);
                    canvas.drawText(mainName, headerCardRect.centerX(), curY, titlePaint);
                    curY += titlePaint.getFontSpacing() * 0.70f;

                    // Texte statique blanc avec ombre rouille foncé
                    subtitlePaint.setTextAlign(Paint.Align.CENTER);
                    subtitlePaint.setTextSize(sp(14f));
                    subtitlePaint.setTypeface(android.graphics.Typeface.create(android.graphics.Typeface.SERIF, android.graphics.Typeface.BOLD_ITALIC));
                    subtitlePaint.setColor(Color.WHITE);
                    subtitlePaint.setShadowLayer(4f, 2f, 2f, Color.rgb(124, 45, 18));
                    canvas.drawText(subChoice, headerCardRect.centerX(), curY, subtitlePaint);
                    curY += subtitlePaint.getFontSpacing() * 0.60f;
                } else {
                    titlePaint.setTextSize(sp(22f) * nameScale);
                    canvas.drawText(titleLine, headerCardRect.centerX(), curY, titlePaint);
                    curY += titlePaint.getFontSpacing() + dp(4f);
                }
            }
            titlePaint.setTextAlign(Paint.Align.LEFT);

            // Tableau des 3 cadres (Points, Réserve, Temps)
            int p = engine.getCurrentPlayer();
            int opp = (p == 0) ? 1 : 0;

            String ptsVal;
            if (isSoloPlayer) {
                ptsVal = engine.getScore(p) + " pts";
            } else {
                String oppTag = (cfg.playerNames != null && cfg.playerNames.length > opp) ? cfg.playerNames[opp] : ("J" + (opp + 1));
                if (oppTag.length() > 6) oppTag = oppTag.substring(0, 5) + ".";
                ptsVal = engine.getScore(p) + " pts (" + oppTag + " : " + engine.getScore(opp) + ")";
            }

            String resVal = String.valueOf(engine.getReserve(p));
            String timeVal;
            if (engine.isPlayerEliminated(p)) {
                timeVal = "ÉLIMINÉ";
            } else if (cfg.maxGameDurationSeconds > 0) {
                timeVal = engine.formatTime(engine.getPlayerRemainingTimeMs(p));
            } else {
                timeVal = engine.formatTime(engine.getPlayerElapsedTimeMs(p));
            }

            String[] labels;
            String[] values;

            if (isSoloPlayer) {
                labels = new String[]{"⭐ POINTS", "⏱️ TEMPS"};
                values = new String[]{ptsVal, timeVal};
            } else {
                labels = new String[]{"⭐ POINTS", "⚓ RÉSERVE", "⏱️ TEMPS"};
                values = new String[]{ptsVal, resVal, timeVal};
            }

            int count = labels.length;
            float cardW = headerCardRect.width() - dp(20f);
            float boxGap = dp(6f);
            float boxW = (cardW - (count - 1) * boxGap) / count;
            float boxH = dp(40f);
            float boxTop = curY;

            for (int b = 0; b < count; b++) {
                float bLeft = padX + b * (boxW + boxGap);
                float bRight = bLeft + boxW;
                boxRect.set(bLeft, boxTop, bRight, boxTop + boxH);

                canvas.drawRoundRect(boxRect, 10f, 10f, boxBgPaint);
                canvas.drawRoundRect(boxRect, 10f, 10f, boxBorderPaint);

                float cx = boxRect.centerX();
                float lY = boxRect.top + dp(13f);
                float vY = boxRect.bottom - dp(8f);

                canvas.drawText(labels[b], cx, lY, boxLabelPaint);

                float maxValW = boxW - dp(6f);
                float origValSz = sp(11.5f);
                boxValuePaint.setTextSize(origValSz);
                float vw = boxValuePaint.measureText(values[b]);
                if (vw > maxValW && maxValW > 0) {
                    boxValuePaint.setTextSize(Math.max(sp(8.5f), origValSz * (maxValW / vw)));
                }
                canvas.drawText(values[b], cx, vY, boxValuePaint);
            }

            float statusY = boxTop + boxH + dp(16f);
            float maxStatusW = headerCardRect.width() - dp(24f);
            float cx = headerCardRect.centerX();

            int localIdx = (viewModel != null) ? viewModel.getLocalPlayerIndex() : -1;
            String statusMsg = null;
            if (localIdx >= 0 && engine.getCurrentPlayer() != localIdx) {
                statusMsg = "🟡 Attente du coup de " + cfg.playerNames[engine.getCurrentPlayer()] + "...";
            } else if (lines.size() > 3) {
                statusMsg = lines.get(3);
            } else if (lines.size() > 2) {
                statusMsg = lines.get(2);
            }

            if (statusMsg != null) {
                statusPaint.setTextAlign(Paint.Align.CENTER);
                statusPaint.setColor(Color.WHITE);
                statusPaint.setShadowLayer(4f, 2f, 2f, Color.rgb(124, 45, 18));
                float origSz = sp(12.5f);
                statusPaint.setTextSize(origSz);

                float tw = statusPaint.measureText(statusMsg);
                if (tw > maxStatusW && maxStatusW > 0) {
                    float scaledSz = Math.max(sp(9f), origSz * (maxStatusW / tw));
                    statusPaint.setTextSize(scaledSz);
                }
                canvas.drawText(statusMsg, cx, statusY, statusPaint);
            }
        }

        if (cellSize <= 0 && getWidth() > 0 && getHeight() > 0) {
            recomputeLayout(getWidth(), getHeight());
        }
        if (cellSize <= 0) return;

        GridGeometry geom = engine.getBoard().getGrid().getGeometry();
        int dispRows = geom.getDispRows();
        int dispCols = geom.getDispCols();
        float boardLeft = offsetX;
        float boardTop = offsetY;
        float boardRight = offsetX + dispCols * cellSize;
        float boardBottom = offsetY + dispRows * cellSize;

        // Sand background around ocean grid
        float sandMargin = Math.max(dp(10f), cellSize * 0.28f);
        sandRect.set(boardLeft - sandMargin, boardTop - sandMargin, boardRight + sandMargin, boardBottom + sandMargin);
        canvas.drawRoundRect(sandRect, 14f, 14f, sandPaint);
        canvas.drawRoundRect(sandRect, 14f, 14f, sandBorderPaint);

        // Sea foam fringe line along shoreline
        tempRect.set(boardLeft - dp(2f), boardTop - dp(2f), boardRight + dp(2f), boardBottom + dp(2f));
        canvas.drawRect(tempRect, sandFoamPaint);

        // 4 Corner Brass Rivets (Bigger, 3D Polished Brass look!)
        float rR = dp(7f); // Bigger rivets!
        float rOff = dp(11f);
        float[] rx = {sandRect.left + rOff, sandRect.right - rOff, sandRect.left + rOff, sandRect.right - rOff};
        float[] ry = {sandRect.top + rOff, sandRect.top + rOff, sandRect.bottom - rOff, sandRect.bottom - rOff};
        for (int i = 0; i < 4; i++) {
            // Outer bronze shadow ring
            canvas.drawCircle(rx[i], ry[i], rR, sandRivetBorderPaint);
            // Polished brass body
            canvas.drawCircle(rx[i], ry[i], rR - dp(1f), sandRivetPaint);
            // Inner 3D shine highlight point
            canvas.drawCircle(rx[i] - dp(1.5f), ry[i] - dp(1.5f), dp(2f), sandRivetHighlightPaint);
        }

        Drawable ocean = getOceanDrawable();
        if (ocean != null) {
            ocean.setBounds((int) boardLeft, (int) boardTop, (int) boardRight, (int) boardBottom);
            ocean.draw(canvas);
        } else {
            tempRect.set(boardLeft, boardTop, boardRight, boardBottom);
            canvas.drawRect(tempRect, waterRevealedPaint);
        }

        // --- Quadrillage et Contenu des Cases (Itération sur l'espace d'affichage dr, dc) ---
        for (int dr = 0; dr < dispRows; dr++) {
            for (int dc = 0; dc < dispCols; dc++) {
                float left = offsetX + dc * cellSize;
                float top = offsetY + dr * cellSize;
                float right = left + cellSize;
                float bottom = top + cellSize;
                float cx = left + cellSize / 2f;
                float cy = top + cellSize / 2f;

                int r = geom.getModelRow(dr, dc);
                int c = geom.getModelCol(dr, dc);

                canvas.drawRect(left, top, right, bottom, gridLinePaint);

                boolean isRev = engine.isRevealed(r, c);
                if (isRev || revealAllForDebug || engine.isGameOver()) {
                    int val = engine.getCell(r, c);

                    if (val == GameEngine.MINE) {
                        float spike = cellSize * 0.35f;
                        canvas.drawLine(cx - spike, cy, cx + spike, cy, mineSpikePaint);
                        canvas.drawLine(cx, cy - spike, cx, cy + spike, mineSpikePaint);
                        canvas.drawCircle(cx, cy, cellSize * 0.24f, minePaint);
                    } else if (val == GameEngine.SHIP) {
                        boolean isSunk = engine.isShipSunkAt(r, c);
                        if (isRev && !isSunk && !revealAllForDebug && !engine.isGameOver()) {
                            // 1. Fond uniforme rouge carbonisé sur la case du bateau touché non coulé
                            canvas.drawRect(left, top, right, bottom, charredRedPaint);
                            canvas.drawRect(left, top, right, bottom, gridLinePaint);

                            // 2. Flamme.gif de la taille de la case (une flamme dédiée par case touchée)
                            if (gridFlammeDrawables != null && r < gridFlammeDrawables.length && c < gridFlammeDrawables[r].length) {
                                if (gridFlammeDrawables[r][c] == null) {
                                    gridFlammeDrawables[r][c] = createFreshGif("flamme");
                                }
                                Drawable flamme = gridFlammeDrawables[r][c];
                                if (flamme != null) {
                                    flamme.setBounds((int) left, (int) top, (int) right, (int) bottom);
                                    flamme.draw(canvas);
                                } else {
                                    canvas.drawCircle(cx, cy, cellSize * 0.22f, hitMarkerPaint);
                                }
                            }
                        }
                    } else if (isRev && val == GameEngine.EMPTY) {
                        boolean blindMode = engine != null && engine.getConfig().blindMode;
                        if (blindMode) {
                            // En mode aveugle : petit drapeau du piquet qui flotte au vent
                            drawFlutteringFlagCell(canvas, left, top, right, bottom, cellSize, r, c, now);
                        } else {
                            int adj = engine.getAdjacentHazardCount(r, c);
                            float textY = cy - (countTextPaint.descent() + countTextPaint.ascent()) / 2f;
                            canvas.drawText(String.valueOf(adj), cx, textY, countTextPaint);
                        }
                    }
                }
            }
        }

        // --- Rendu des Bateaux avec leurs GIF ---
        for (Ship ship : engine.getShipsMap().values()) {
            boolean isSunk = engine.isShipSunkAt(ship.startRow, ship.startCol);
            boolean isShipVisible = revealAllForDebug || engine.isGameOver() || isSunk;

            if (isShipVisible) {
                int minDr = Integer.MAX_VALUE;
                int maxDr = Integer.MIN_VALUE;
                int minDc = Integer.MAX_VALUE;
                int maxDc = Integer.MIN_VALUE;

                for (Cell sc : ship.getOccupiedCells()) {
                    int sr = sc.getRow();
                    int scol = sc.getCol();
                    int dr, dc;
                    if (!geom.isRotated()) {
                        dr = sr;
                        dc = scol;
                    } else {
                        dr = scol;
                        dc = sr;
                    }
                    if (dr < minDr) minDr = dr;
                    if (dr > maxDr) maxDr = dr;
                    if (dc < minDc) minDc = dc;
                    if (dc > maxDc) maxDc = dc;
                }

                float m = cellSize * 0.05f;
                float sLeft = offsetX + minDc * cellSize + m;
                float sTop = offsetY + minDr * cellSize + m;
                float sRight = offsetX + (maxDc + 1) * cellSize - m;
                float sBottom = offsetY + (maxDr + 1) * cellSize - m;

                boolean drawHorizontal = (geom.isRotated() != ship.horizontal);
                Drawable gif = getShipGifDrawable(ship.length, drawHorizontal);

                canvas.save();
                if (ship.reversed) {
                    float cx = (sLeft + sRight) / 2f;
                    float cy = (sTop + sBottom) / 2f;
                    if (drawHorizontal) {
                        canvas.scale(-1f, 1f, cx, cy);
                    } else {
                        canvas.scale(1f, -1f, cx, cy);
                    }
                }

                if (gif != null) {
                    gif.setBounds((int) sLeft, (int) sTop, (int) sRight, (int) sBottom);
                    gif.draw(canvas);
                } else {
                    tempRect.set(sLeft, sTop, sRight, sBottom);
                    canvas.drawRoundRect(tempRect, cellSize * 0.2f, cellSize * 0.2f, shipPaint);
                }
                canvas.restore();
            }
        }

        // Rendu des animations GIF éphémères (remou.gif et explosion.gif)
        renderEphemeralEffects(canvas, now);

        // Console Panel Housing Frame avec fond_tableau_bord.png éclairci
        if (dashBg != null) {
            dashBg.setBounds((int) consoleRect.left, (int) consoleRect.top, (int) consoleRect.right, (int) consoleRect.bottom);
            canvas.save();
            clipPath.reset();
            clipPath.addRoundRect(consoleRect, 16f, 16f, android.graphics.Path.Direction.CW);
            canvas.clipPath(clipPath);
            dashBg.draw(canvas);
            canvas.drawRoundRect(consoleRect, 16f, 16f, lightOverlayPaint);
            canvas.restore();
        } else {
            canvas.drawRoundRect(consoleRect, 16f, 16f, consoleBgPaint);
        }
        canvas.drawRoundRect(consoleRect, 16f, 16f, consoleBezelPaint);

        if (engine.isGameOver()) {
            if (btnReset.width() <= 0) {
                recomputeLayout(getWidth(), getHeight());
            }
            drawDashboardControlInstrument(canvas, btnReset, "⚓ Nouvelle partie", 4, true, false);
        } else {
            boolean isSolo = (engine != null && engine.getConfig().playerNames != null && engine.getConfig().playerNames.length == 1);
            if (!isSolo && engine != null) {
                boolean awaiting = engine.isAwaitingReserveChoice() && engine.countActivePlayers() > 1;
                int rem = engine.getReserve(engine.getCurrentPlayer());

                boolean replayHighlight = awaiting && engine.canUseReserveToReplay();
                drawDashboardControlInstrument(canvas, btnReplay, "🔄 Rejouer (" + rem + ")", 0, engine.canUseReserveToReplay(), replayHighlight);
                drawDashboardControlInstrument(canvas, btnEndTurn, "🔔 Suivant", 1, awaiting, awaiting);
            }

            boolean canAction = engine != null && !engine.isAwaitingReserveChoice() && !engine.isPlayerEliminated(engine.getCurrentPlayer());
            boolean blindMode = (engine != null && engine.getConfig().blindMode);
            if (!blindMode) {
                drawDashboardControlInstrument(canvas, btnDiscovery, "📡 Découverte", 2, canAction, false);
            }

            boolean hasMines = (engine != null && engine.getConfig().numMines > 0);
            if (hasMines) {
                String mineLabel = isDetectMineMode ? "💣 Mine ON" : "💣 Mine ?";
                drawDashboardControlInstrument(canvas, btnDetectMine, mineLabel, 3, canAction, false);
            }

            boolean trialMode = engine != null && engine.getConfig().trialMode;
            if (trialMode) {
                drawDashboardControlInstrument(canvas, btnReset, "⚓ Relancer", 4, true, false);
                drawDashboardControlInstrument(canvas, btnDebug, revealAllForDebug ? "👁️ Masquer" : "👁️ Voir carte", 5, true, false);
            }
        }
    }

    private void checkNewShotAudioAndEffects() {
        if (engine == null) return;

        boolean silent = engine.getConfig().silent;
        if (soundManager != null) {
            soundManager.setMuted(silent);
        }

        if (engine.isGameOver() && !playedFinSound) {
            playedFinSound = true;
            if (soundManager != null) {
                soundManager.playFin();
            }
        }

        GameEngine.ShotResult lastRes = engine.getLastResult();
        if (lastRes != null && lastRes.isShot && lastRes != lastProcessedResult) {
            lastProcessedResult = lastRes;
            // Déclenche l'animation de pulsation 2x du nom du joueur lors d'un coup réussi
            turnChangeAnimStartTime = System.currentTimeMillis();

            if (soundManager == null) {
                soundManager = new SoundManager(getContext());
            }
            soundManager.setMuted(silent);

            if (lastRes.outcome == GameEngine.Outcome.SUNK) {
                soundManager.playGlouglou();
                soundManager.playBoum();

                // 1.5s remou.gif plus gros sur CHAQUE case du bateau coulé
                Ship ship = engine.getShipAt(lastRes.row, lastRes.col);
                if (ship != null) {
                    for (int i = 0; i < ship.length; i++) {
                        int r = ship.horizontal ? ship.startRow : ship.startRow + i;
                        int c = ship.horizontal ? ship.startCol + i : ship.startCol;

                        // Effacer la flamme de cette case car le bateau est coulé
                        if (gridFlammeDrawables != null && r < gridFlammeDrawables.length && c < gridFlammeDrawables[r].length) {
                            gridFlammeDrawables[r][c] = null;
                        }

                        addEphemeralEffect(r, c, GameAnimation.TYPE_SPLASH, 1500L); // remou.gif 1.5s sur chaque case
                    }
                }
                addEphemeralEffect(lastRes.row, lastRes.col, GameAnimation.TYPE_EXPLOSION, 1000L); // explosion.gif
            } else if (lastRes.outcome == GameEngine.Outcome.MINE_DETECTED) {
                soundManager.playBeepBeepBeep();
                addEphemeralEffect(lastRes.row, lastRes.col, GameAnimation.TYPE_FLASH_GREEN_MINE, 1080L);
            } else if (lastRes.outcome == GameEngine.Outcome.HIT || lastRes.outcome == GameEngine.Outcome.MINE) {
                soundManager.playBoum();
                addEphemeralEffect(lastRes.row, lastRes.col, GameAnimation.TYPE_EXPLOSION, 1000L); // explosion.gif
            } else if (lastRes.outcome == GameEngine.Outcome.WATER) {
                if (lastRes.message != null && lastRes.message.contains("échec")) {
                    soundManager.playBuzzer();
                } else {
                    soundManager.playPlouf();
                    addEphemeralEffect(lastRes.row, lastRes.col, GameAnimation.TYPE_SPLASH, 1100L); // remou.gif (splash)
                }
            }
        }
    }

    private void addEphemeralEffect(int row, int col, int type, long durationMs) {
        if (row < 0 || col < 0 || engine == null) return;
        GridGeometry geom = engine.getBoard().getGrid().getGeometry();
        int dr, dc;
        if (!geom.isRotated()) {
            dr = row;
            dc = col;
        } else if (geom.isLandscape()) {
            dr = col;
            dc = row;
        } else {
            dr = col;
            dc = engine.getConfig().gridHeight - 1 - row;
        }

        if (type == GameAnimation.TYPE_FLASH_GREEN_MINE) {
            animationManager.addEffect(new GameAnimation(dr, dc, type, System.currentTimeMillis(), durationMs, null));
            return;
        }
        String gifName = (type == GameAnimation.TYPE_SPLASH) ? "remou" : "explosion";
        Drawable d = createFreshGif(gifName);
        animationManager.addEffect(new GameAnimation(dr, dc, type, System.currentTimeMillis(), durationMs, d));
    }

    private void renderEphemeralEffects(Canvas canvas, long now) {
        animationManager.renderEffects(canvas, offsetX, offsetY, cellSize, now);
    }

    private void drawFlutteringFlagCell(Canvas canvas, float left, float top, float right, float bottom, float cellSize, int r, int c, long now) {
        float poleX = left + cellSize * 0.28f;
        float poleTop = top + cellSize * 0.15f;
        float poleBottom = bottom - cellSize * 0.12f;

        // 1. Piquet (Vertical Wooden/Brass Pole)
        canvas.drawLine(poleX, poleTop, poleX, poleBottom, flagPolePaint);
        canvas.drawCircle(poleX, poleBottom, dp(1.5f), flagPolePaint);

        // 2. Drapeau flottant au vent (Sine wave animation)
        float flagW = cellSize * 0.52f;
        float flagH = cellSize * 0.36f;
        float flagTop = poleTop + dp(1f);

        double phase = (now / 160.0) + (r * 1.5 + c * 2.3);
        float wave1 = (float) (Math.sin(phase) * (cellSize * 0.07f));
        float wave2 = (float) (Math.cos(phase * 1.2) * (cellSize * 0.05f));

        flagPath.reset();
        flagPath.moveTo(poleX, flagTop);
        flagPath.cubicTo(
                poleX + flagW * 0.4f, flagTop + wave1,
                poleX + flagW * 0.7f, flagTop - wave2,
                poleX + flagW, flagTop + wave1 * 0.5f
        );
        flagPath.lineTo(poleX + flagW, flagTop + flagH + wave1 * 0.5f);
        flagPath.cubicTo(
                poleX + flagW * 0.7f, flagTop + flagH - wave2,
                poleX + flagW * 0.4f, flagTop + flagH + wave1,
                poleX, flagTop + flagH
        );
        flagPath.close();

        canvas.drawPath(flagPath, flagFillPaint);
        canvas.drawPath(flagPath, flagBorderPaint);
    }

    private void drawDashboardControlInstrument(Canvas canvas, RectF rect, String label, int type, boolean enabled, boolean pulseHighlight) {
        if (rect == null || rect.width() <= 0 || rect.height() <= 0) return;

        float instHeight = rect.height() * 0.58f;
        float plateHeight = rect.height() * 0.38f;

        float instTop = rect.top;
        float plateTop = rect.bottom - plateHeight;

        nameplateRect.set(rect.left + dp(2f), plateTop, rect.right - dp(2f), rect.bottom);

        int topColor, bottomColor, borderColor, textColor, symbolColor;
        long now = System.currentTimeMillis();

        if (pulseHighlight) {
            postInvalidateOnAnimation();
        }

        if (!enabled) {
            topColor = Color.rgb(40, 50, 65);
            bottomColor = Color.rgb(20, 28, 40);
            borderColor = Color.rgb(71, 85, 105);
            textColor = Color.rgb(148, 163, 184);
            symbolColor = Color.rgb(100, 116, 139);
        } else {
            textColor = Color.WHITE;
            switch (type) {
                case 0: // Rejouer
                    topColor = Color.rgb(14, 165, 233);
                    bottomColor = Color.rgb(3, 105, 161);
                    borderColor = Color.rgb(56, 189, 248);
                    symbolColor = Color.rgb(56, 189, 248);
                    break;
                case 1: // Suivant / Buzzer
                    topColor = Color.rgb(220, 38, 38);
                    bottomColor = Color.rgb(127, 29, 29);
                    borderColor = Color.rgb(251, 191, 36);
                    symbolColor = Color.rgb(251, 146, 60);
                    break;
                case 2: // Découverte / Sonar
                    topColor = Color.rgb(15, 118, 110);
                    bottomColor = Color.rgb(4, 47, 46);
                    borderColor = Color.rgb(56, 189, 248);
                    symbolColor = Color.rgb(56, 189, 248);
                    break;
                case 3: // Détecter Mine
                    if (isDetectMineMode) {
                        topColor = Color.rgb(220, 38, 38);
                        bottomColor = Color.rgb(127, 29, 29);
                        borderColor = Color.rgb(251, 191, 36);
                        symbolColor = Color.rgb(251, 191, 36);
                    } else {
                        topColor = Color.rgb(180, 83, 9);
                        bottomColor = Color.rgb(69, 26, 3);
                        borderColor = Color.rgb(245, 158, 11);
                        symbolColor = Color.rgb(245, 158, 11);
                    }
                    break;
                case 4: // Nouvelle partie / Relancer
                    topColor = Color.rgb(217, 119, 6);
                    bottomColor = Color.rgb(120, 53, 15);
                    borderColor = Color.rgb(251, 191, 36);
                    symbolColor = Color.rgb(251, 191, 36);
                    break;
                default: // Debug / Voir carte
                    topColor = Color.rgb(51, 65, 85);
                    bottomColor = Color.rgb(30, 41, 59);
                    borderColor = Color.rgb(56, 189, 248);
                    symbolColor = Color.rgb(56, 189, 248);
                    break;
            }

            if (pulseHighlight) {
                boolean flashGold = (now % 400) < 200;
                borderColor = flashGold ? Color.rgb(255, 230, 100) : Color.rgb(220, 38, 38);
                symbolColor = flashGold ? Color.rgb(255, 240, 150) : Color.rgb(255, 200, 100);
            }
        }

        canvas.save();
        if (pulseHighlight) {
            float scale = 1.0f + 0.22f * (float) Math.abs(Math.sin((now / 150.0)));
            canvas.scale(scale, scale, rect.centerX(), rect.centerY());
        }

        // Instrument Housing Oval
        tempRect.set(rect.centerX() - instHeight * 0.42f, instTop, rect.centerX() + instHeight * 0.42f, instTop + instHeight * 0.84f);
        android.graphics.LinearGradient instGrad = new android.graphics.LinearGradient(
                tempRect.left, tempRect.top, tempRect.left, tempRect.bottom,
                topColor, bottomColor, android.graphics.Shader.TileMode.CLAMP
        );
        btnMarineFillPaint.setShader(instGrad);
        canvas.drawOval(tempRect, btnMarineFillPaint);
        btnMarineFillPaint.setShader(null);

        btnMarineBorderPaint.setColor(borderColor);
        canvas.drawOval(tempRect, btnMarineBorderPaint);

        // Instrument Symbol / Drawing
        instrumentSymbolPaint.setTextSize(instHeight * 0.52f);
        instrumentSymbolPaint.setColor(symbolColor);

        String symbolStr = "⚓";
        if (type == 0) symbolStr = "🔄";
        else if (type == 1) symbolStr = "🔔";
        else if (type == 2) symbolStr = "📡";
        else if (type == 3) symbolStr = "💣";
        else if (type == 4) symbolStr = "⚓";
        else if (type == 5) symbolStr = "👁️";

        canvas.drawText(symbolStr, rect.centerX(), instTop + instHeight * 0.65f, instrumentSymbolPaint);

        // Ornate Brass Nameplate
        android.graphics.LinearGradient plateGrad = new android.graphics.LinearGradient(
                nameplateRect.left, nameplateRect.top, nameplateRect.left, nameplateRect.bottom,
                Color.rgb(217, 119, 6), Color.rgb(120, 53, 15), android.graphics.Shader.TileMode.CLAMP
        );
        nameplateFillPaint.setShader(plateGrad);
        canvas.drawRoundRect(nameplateRect, 6f, 6f, nameplateFillPaint);
        nameplateFillPaint.setShader(null);

        nameplateBorderPaint.setColor(Color.rgb(251, 191, 36));
        canvas.drawRoundRect(nameplateRect, 6f, 6f, nameplateBorderPaint);

        // Engraved text on nameplate
        nameplateTextPaint.setColor(textColor);
        nameplateTextPaint.setTextSize(Math.min(sp(10f), plateHeight * 0.55f));

        float pY = nameplateRect.centerY() - (nameplateTextPaint.descent() + nameplateTextPaint.ascent()) / 2f;
        nameplateTextPaint.setShadowLayer(2f, 1f, 1f, Color.argb(180, 0, 0, 0));

        String cleanLabel = label.replaceAll("[^\\p{L}\\p{N}\\s\\?\\(\\)]", "").trim();
        canvas.drawText(cleanLabel, nameplateRect.centerX(), pY, nameplateTextPaint);
        nameplateTextPaint.clearShadowLayer();

        canvas.restore();
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float x = event.getX();
        float y = event.getY();
        int action = event.getAction();

        if (action == MotionEvent.ACTION_DOWN) {
            touchDownX = x;
            touchDownY = y;
            isLongPressHandled = false;
            touchDownRow = -1;
            touchDownCol = -1;

            if (engine != null && cellSize > 0) {
                GridGeometry geom = engine.getBoard().getGrid().getGeometry();
                int[] rc = geom.screenToGrid(x, y);
                if (rc != null) {
                    touchDownRow = rc[0];
                    touchDownCol = rc[1];
                    longPressHandler.removeCallbacks(longPressRunnable);
                    longPressHandler.postDelayed(longPressRunnable, 450L);
                }
            }
            return true;
        } else if (action == MotionEvent.ACTION_MOVE) {
            if (Math.hypot(x - touchDownX, y - touchDownY) > dp(10f)) {
                longPressHandler.removeCallbacks(longPressRunnable);
            }
            return true;
        } else if (action == MotionEvent.ACTION_UP) {
            longPressHandler.removeCallbacks(longPressRunnable);

            if (isLongPressHandled) {
                return true;
            }

            if (btnGear.contains(x, y)) {
                if (optionsClickListener != null) {
                    optionsClickListener.onOpenGameOptions();
                }
                return true;
            }

            int localIdx = (viewModel != null) ? viewModel.getLocalPlayerIndex() : -1;

            if (btnReplay.contains(x, y)) {
                if (localIdx >= 0 && engine.getCurrentPlayer() != localIdx) {
                    Toast.makeText(getContext(), "Attente du tour de " + engine.getConfig().playerNames[engine.getCurrentPlayer()], Toast.LENGTH_SHORT).show();
                    return true;
                }
                if (engine.useReserveToReplay()) {
                    if (viewModel != null) viewModel.sendReplay();
                    invalidate();
                }
                return true;
            }
            if (btnEndTurn.contains(x, y)) {
                if (localIdx >= 0 && engine.getCurrentPlayer() != localIdx) {
                    Toast.makeText(getContext(), "Attente du tour de " + engine.getConfig().playerNames[engine.getCurrentPlayer()], Toast.LENGTH_SHORT).show();
                    return true;
                }
                if (engine.isAwaitingReserveChoice() && engine.countActivePlayers() > 1) {
                    engine.endTurn();
                    if (viewModel != null) viewModel.sendEndTurn();
                    invalidate();
                }
                return true;
            }

            if (btnDiscovery.contains(x, y)) {
                if (localIdx >= 0 && engine.getCurrentPlayer() != localIdx) {
                    Toast.makeText(getContext(), "Attente du tour de " + engine.getConfig().playerNames[engine.getCurrentPlayer()], Toast.LENGTH_SHORT).show();
                    return true;
                }
                if (engine.executeDiscovery()) {
                    if (viewModel != null) viewModel.sendDiscovery();
                    invalidate();
                }
                return true;
            }

            if (btnDetectMine.contains(x, y)) {
                if (localIdx >= 0 && engine.getCurrentPlayer() != localIdx) {
                    Toast.makeText(getContext(), "Attente du tour de " + engine.getConfig().playerNames[engine.getCurrentPlayer()], Toast.LENGTH_SHORT).show();
                    return true;
                }
                isDetectMineMode = !isDetectMineMode;
                invalidate();
                return true;
            }

            if (btnReset.contains(x, y)) {
                engine.newGame();
                int gw = engine.getConfig().gridWidth;
                int gh = engine.getConfig().gridHeight;
                gridFlammeDrawables = new Drawable[gh][gw];
                revealAllForDebug = false;
                isDetectMineMode = false;
                lastProcessedResult = null;
                animationManager.clear();
                playedFinSound = false;
                invalidate();
                removeCallbacks(tickerRunnable);
                post(tickerRunnable);
                if (viewModel != null) viewModel.sendNewGame(engine.getCurrentSeed());
                return true;
            }
            boolean trialMode = engine != null && engine.getConfig().trialMode;
            if (trialMode && btnDebug.contains(x, y)) {
                revealAllForDebug = !revealAllForDebug;
                invalidate();
                return true;
            }

            if (engine != null) {
                GridGeometry geom = engine.getBoard().getGrid().getGeometry();
                int[] rc = geom.screenToGrid(x, y);
                if (rc != null) {
                    int row = rc[0];
                    int col = rc[1];
                    if (localIdx >= 0 && engine.getCurrentPlayer() != localIdx) {
                        Toast.makeText(getContext(), "C'est le tour de " + engine.getConfig().playerNames[engine.getCurrentPlayer()] + " !", Toast.LENGTH_SHORT).show();
                        return true;
                    }
                    Fire fire = new Fire(row, col);
                    GameEngine.ShotResult res;
                    if (isDetectMineMode) {
                        res = fire.executeDetectMine(engine);
                        isDetectMineMode = false;
                        if (res != null && res.outcome != GameEngine.Outcome.ALREADY_REVEALED) {
                            saveStats();
                            if (viewModel != null) viewModel.sendDetectMine(row, col);
                        }
                    } else {
                        res = fire.executeShoot(engine);
                        if (res != null && res.outcome != GameEngine.Outcome.ALREADY_REVEALED) {
                            saveStats();
                            if (viewModel != null) viewModel.sendShoot(row, col);
                        }
                    }
                    if (engine.isGameOver()) {
                        recomputeLayout(getWidth(), getHeight());
                    }
                    invalidate();
                    return true;
                }
            }
        }
        return super.onTouchEvent(event);
    }
}