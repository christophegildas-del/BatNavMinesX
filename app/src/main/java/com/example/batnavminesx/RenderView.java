package com.example.batnavminesx;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.AttributeSet;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Toast;

import androidx.core.content.ContextCompat;

import com.example.batnavminesx.animation.AnimatedGif;
import com.example.batnavminesx.animation.GameAnimationManager;
import com.example.batnavminesx.audio.SoundManager;
import com.example.batnavminesx.dashboard.BottomDashBoard;
import com.example.batnavminesx.dashboard.ConsoleRenderer;
import com.example.batnavminesx.dashboard.GridRenderer;
import com.example.batnavminesx.dashboard.HeaderRenderer;
import com.example.batnavminesx.dashboard.ShipRenderer;
import com.example.batnavminesx.dashboard.TopDashBoard;
import com.example.batnavminesx.model.Fire;
import com.example.batnavminesx.model.GameAnimation;
import com.example.batnavminesx.model.GridCoord;
import com.example.batnavminesx.model.GridGeometry;
import com.example.batnavminesx.model.Ship;

import java.util.HashMap;
import java.util.Map;

public class RenderView extends View {

    public interface OnOpenOptionsListener {
        void onOpenGameOptions();
    }

    private GameEngine engine;
    private GameViewModel viewModel;
    private SoundManager soundManager;
    private OnOpenOptionsListener optionsClickListener;

    private boolean revealAllForDebug = false;
    private boolean isDetectMineMode = false;
    private boolean playedFinSound = false;
    private GameEngine.ShotResult lastProcessedResult;

    private final Handler longPressHandler = new Handler(Looper.getMainLooper());
    private int touchDownRow = -1;
    private int touchDownCol = -1;
    private float touchDownX = 0f;
    private float touchDownY = 0f;
    private boolean isLongPressHandled = false;
    private boolean isTouchActive = false;

    private final Runnable longPressRunnable = new Runnable() {
        @Override
        public void run() {
            if (!isAttachedToWindow() || !isTouchActive || engine == null) return;
            final int r = touchDownRow;
            final int c = touchDownCol;
            if (r < 0 || c < 0) return;
            if (engine.getConfig().numMines <= 0) return;

            int localIdx = (viewModel != null) ? viewModel.getLocalPlayerIndex() : -1;
            if (localIdx >= 0 && engine.getCurrentPlayer() != localIdx) return;

            isLongPressHandled = true;
            longPressHandler.removeCallbacks(this);
            try {
                performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            } catch (Exception ignored) {}

            GameEngine.ShotResult res = engine.detectMine(r, c);
            if (res != null && res.outcome != GameEngine.Outcome.ALREADY_REVEALED) {
                saveStats();
                if (viewModel != null) {
                    viewModel.sendDetectMine(r, c);
                }
            }
            if (engine.isGameOver()) recomputeLayout(getWidth(), getHeight());
            invalidate();
        }
    };

    private final TopDashBoard topDashBoard = new TopDashBoard();
    private final BottomDashBoard bottomDashBoard = new BottomDashBoard();
    private final HeaderRenderer headerRenderer = new HeaderRenderer();
    private final GridRenderer gridRenderer = new GridRenderer();
    private final ShipRenderer shipRenderer = new ShipRenderer();
    private final ConsoleRenderer consoleRenderer = new ConsoleRenderer();
    private final GameAnimationManager animationManager = new GameAnimationManager();

    private AnimatedGif[][] gridFlammeDrawables;
    private final Map<String, AnimatedGif> shipGifCache = new HashMap<>();
    private AnimatedGif oceanAnimatedGif;
    private Drawable dashboardBgDrawable;

    private float cellSize;
    private float offsetX;
    private float offsetY;
    private int topSystemInset = 0;
    private int bottomSystemInset = 0;

    private int lastObservedPlayer = -1;
    private long turnChangeAnimStartTime = -1L;

    // Paints
    private final Paint headerBgPaint = new Paint();
    private final Paint headerBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint titlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint subtitlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint statusPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint trophyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gearTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint boxBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint boxBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint boxLabelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint boxValuePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint waterFallbackPaint = new Paint();
    private final Paint gridLinePaint = new Paint();
    private final Paint shipPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint minePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mineSpikePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint countTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint axisLabelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint charredRedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hitMarkerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint consoleBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint consoleBezelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint lightOverlayPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint btnMarineFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint btnMarineBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint instrumentSymbolPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint nameplateFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint nameplateBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint nameplateTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint flagPolePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint flagFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint flagBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sandPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sandBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sandRivetPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sandRivetBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sandRivetHighlightPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sandFoamPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private HeaderRenderer.Style headerStyle;
    private GridRenderer.Style gridStyle;

    private final Runnable tickerRunnable = new Runnable() {
        @Override
        public void run() {
            if (engine != null) {
                if (!engine.isGameOver()) engine.updateTimers();
                invalidate();
                postDelayed(this, 300L);
            }
        }
    };

    public RenderView(Context context) { super(context); init(); }
    public RenderView(Context context, AttributeSet attrs) { super(context, attrs); init(); }

    private void init() {
        headerBgPaint.setColor(Color.rgb(110, 71, 42));
        headerBorderPaint.setColor(Color.rgb(217, 119, 6));
        headerBorderPaint.setStyle(Paint.Style.STROKE);
        headerBorderPaint.setStrokeWidth(3.5f);

        titlePaint.setColor(Color.WHITE);
        titlePaint.setShadowLayer(4f, 2f, 2f, Color.rgb(124, 45, 18));
        titlePaint.setTypeface(android.graphics.Typeface.create(android.graphics.Typeface.SERIF, android.graphics.Typeface.BOLD));

        subtitlePaint.setColor(Color.WHITE);
        subtitlePaint.setShadowLayer(4f, 2f, 2f, Color.rgb(124, 45, 18));
        subtitlePaint.setTypeface(android.graphics.Typeface.create(android.graphics.Typeface.SERIF, android.graphics.Typeface.BOLD_ITALIC));

        statusPaint.setColor(Color.WHITE);
        statusPaint.setShadowLayer(4f, 2f, 2f, Color.rgb(124, 45, 18));
        statusPaint.setTypeface(android.graphics.Typeface.create(android.graphics.Typeface.SERIF, android.graphics.Typeface.BOLD));

        boxBgPaint.setColor(Color.rgb(15, 23, 42));
        boxBorderPaint.setColor(Color.rgb(56, 189, 248));
        boxBorderPaint.setStyle(Paint.Style.STROKE);
        boxBorderPaint.setStrokeWidth(2f);

        boxLabelPaint.setColor(Color.rgb(148, 163, 184));
        boxLabelPaint.setTextAlign(Paint.Align.CENTER);
        boxLabelPaint.setFakeBoldText(true);

        boxValuePaint.setColor(Color.rgb(241, 250, 238));
        boxValuePaint.setTextAlign(Paint.Align.CENTER);
        boxValuePaint.setFakeBoldText(true);

        gearTextPaint.setTextAlign(Paint.Align.CENTER);
        waterFallbackPaint.setColor(Color.rgb(65, 90, 119));
        gridLinePaint.setColor(Color.argb(120, 56, 189, 248));
        gridLinePaint.setStrokeWidth(1.5f);
        gridLinePaint.setStyle(Paint.Style.STROKE);
        shipPaint.setColor(Color.rgb(142, 202, 230));
        minePaint.setColor(Color.rgb(230, 57, 70));
        mineSpikePaint.setColor(Color.rgb(241, 250, 238));
        mineSpikePaint.setStrokeWidth(3f);
        countTextPaint.setColor(Color.rgb(241, 250, 238));
        countTextPaint.setTextAlign(Paint.Align.CENTER);
        countTextPaint.setFakeBoldText(true);

        axisLabelPaint.setColor(Color.rgb(92, 58, 33));
        axisLabelPaint.setFakeBoldText(true);

        charredRedPaint.setColor(Color.rgb(127, 29, 29));
        hitMarkerPaint.setColor(Color.rgb(239, 68, 68));
        consoleBgPaint.setColor(Color.rgb(110, 71, 42));
        consoleBezelPaint.setColor(Color.rgb(217, 119, 6));
        consoleBezelPaint.setStyle(Paint.Style.STROKE);
        consoleBezelPaint.setStrokeWidth(3.5f);
        lightOverlayPaint.setColor(Color.argb(125, 255, 255, 255));
        btnMarineBorderPaint.setStyle(Paint.Style.STROKE);
        btnMarineBorderPaint.setStrokeWidth(3f);
        instrumentSymbolPaint.setTextAlign(Paint.Align.CENTER);
        nameplateBorderPaint.setStyle(Paint.Style.STROKE);
        nameplateBorderPaint.setStrokeWidth(2f);
        nameplateTextPaint.setTextAlign(Paint.Align.CENTER);
        nameplateTextPaint.setFakeBoldText(true);

        sandPaint.setColor(Color.parseColor("#F5E6CA"));
        sandBorderPaint.setColor(Color.parseColor("#C29B6A"));
        sandBorderPaint.setStyle(Paint.Style.STROKE);
        sandBorderPaint.setStrokeWidth(3.5f);
        sandRivetPaint.setColor(Color.rgb(217, 160, 40));
        sandRivetBorderPaint.setColor(Color.rgb(120, 75, 20));
        sandRivetBorderPaint.setStyle(Paint.Style.STROKE);
        sandRivetBorderPaint.setStrokeWidth(2f);
        sandRivetHighlightPaint.setColor(Color.rgb(255, 230, 130));
        sandFoamPaint.setColor(Color.argb(160, 224, 242, 254));
        sandFoamPaint.setStyle(Paint.Style.STROKE);
        sandFoamPaint.setStrokeWidth(3.5f);

        flagPolePaint.setColor(Color.rgb(220, 38, 38));
        flagPolePaint.setStyle(Paint.Style.STROKE);
        flagPolePaint.setStrokeWidth(3.8f);
        flagFillPaint.setColor(Color.rgb(250, 204, 21));
        flagBorderPaint.setColor(Color.rgb(124, 75, 40));
        flagBorderPaint.setStyle(Paint.Style.STROKE);
        flagBorderPaint.setStrokeWidth(1.2f);

        float dens = getResources().getDisplayMetrics().density;
        float sdens = getResources().getDisplayMetrics().scaledDensity;

        headerStyle = new HeaderRenderer.Style(headerBgPaint, headerBorderPaint, lightOverlayPaint,
                boxBgPaint, boxBorderPaint, boxLabelPaint, boxValuePaint, titlePaint, subtitlePaint,
                statusPaint, trophyPaint, gearTextPaint, dens, sdens);
        gridStyle = new GridRenderer.Style(sandPaint, sandBorderPaint, sandFoamPaint, sandRivetPaint,
                sandRivetBorderPaint, sandRivetHighlightPaint, waterFallbackPaint, gridLinePaint,
                minePaint, mineSpikePaint, charredRedPaint, hitMarkerPaint, countTextPaint,
                axisLabelPaint, flagPolePaint, flagFillPaint, flagBorderPaint, dens);

        soundManager = new SoundManager(getContext());
    }

    public void setOnOpenOptionsListener(OnOpenOptionsListener listener) { this.optionsClickListener = listener; }
    public void setViewModel(GameViewModel viewModel) { this.viewModel = viewModel; }

    public void setEngine(GameEngine engine) {
        boolean changed = (this.engine != engine);
        this.engine = engine;
        if (changed) {
            this.lastProcessedResult = (engine != null) ? engine.getLastResult() : null;
            this.animationManager.clear();
            this.playedFinSound = false;
            if (engine != null) {
                int gw = engine.getConfig().gridWidth;
                int gh = engine.getConfig().gridHeight;
                gridFlammeDrawables = new AnimatedGif[gh][gw];
            }
        }
        recomputeLayout(getWidth(), getHeight());
        invalidate();
        removeCallbacks(tickerRunnable);
        post(tickerRunnable);
    }

    public void reloadConfig() {
        Context ctx = getContext();
        GameConfig cfg = GameConfig.load(ctx);
        engine = new GameEngine(cfg);
        engine.loadDailyStats(com.example.batnavminesx.ui.dashboard.StatsStorage.load(ctx));
        gridFlammeDrawables = new AnimatedGif[cfg.gridHeight][cfg.gridWidth];
        revealAllForDebug = false;
        isDetectMineMode = false;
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
            com.example.batnavminesx.ui.dashboard.StatsStorage.save(getContext(), engine.getDailyStatsSnapshot());
        }
    }

    private float dp(float v) { return v * getResources().getDisplayMetrics().density; }
    private float sp(float v) { return v * getResources().getDisplayMetrics().scaledDensity; }

    private Drawable getDashboardBgDrawable() {
        if (dashboardBgDrawable == null) {
            try { dashboardBgDrawable = ContextCompat.getDrawable(getContext(), R.drawable.fond_tableau_bord); }
            catch (Exception ignored) {}
        }
        return dashboardBgDrawable;
    }

    private AnimatedGif getOceanAnimatedGif() {
        if (oceanAnimatedGif == null) {
            try {
                int resId = getResources().getIdentifier("ocean", "drawable", getContext().getPackageName());
                if (resId != 0) {
                    oceanAnimatedGif = new AnimatedGif(getContext(), resId);
                }
            } catch (Exception ignored) {}
        }
        return oceanAnimatedGif;
    }

    private AnimatedGif createFreshAnimatedGif(String name) {
        try {
            int resId = getResources().getIdentifier(name, "drawable", getContext().getPackageName());
            if (resId != 0) {
                return new AnimatedGif(getContext(), resId);
            }
        } catch (Exception ignored) {}
        return null;
    }

    private AnimatedGif getShipGifDrawable(int length, boolean horizontal) {
        String name = "";
        if (length == 5) name = horizontal ? "porte_avions" : "porte_avions_v";
        else if (length == 4) name = horizontal ? "croiseur" : "croiseur_v";
        else if (length == 3) name = horizontal ? "sous_marin" : "sous_marin_v";
        else if (length == 2) name = horizontal ? "torpilleur" : "torpilleur_v";
        if (name.isEmpty()) return null;

        AnimatedGif d = shipGifCache.get(name);
        if (d == null) {
            d = createFreshAnimatedGif(name);
            if (d != null) shipGifCache.put(name, d);
        }
        return d;
    }

    private void recomputeLayout(int w, int h) {
        if (w <= 0 || h <= 0 || engine == null) return;

        float padH = dp(12f);
        float topInset = Math.max(getPaddingTop(), topSystemInset) + dp(12f);
        float bottomInset = Math.max(getPaddingBottom(), bottomSystemInset) + dp(12f);

        boxLabelPaint.setTextSize(sp(9f));
        boxValuePaint.setTextSize(sp(12f));

        GameConfig cfg = engine.getConfig();
        boolean isSolo = cfg.playerNames != null && cfg.playerNames.length == 1;
        float headerHeight = dp(125f);
        float btnHeight = dp(50f);
        float btnGap = dp(6f);
        float footerHeight = isSolo ? (btnHeight + dp(12f)) : (btnHeight * 2f + btnGap + dp(12f));

        boolean isLandscape = w > h;
        float sidebarW = isLandscape ? Math.min(dp(320f), w * 0.36f) : 0f;

        if (isLandscape) {
            float headerH = headerHeight - dp(6f);
            float availSidebarH = Math.max(1f, (h - bottomInset) - topInset);
            float equalSpacing = Math.max(dp(8f), (availSidebarH - headerH - footerHeight) / 3f);
            float headerTop = topInset + equalSpacing;
            topDashBoard.headerCardRect.set(padH, headerTop, sidebarW - padH, headerTop + headerH);
            float consoleTop = topDashBoard.headerCardRect.bottom + equalSpacing;
            bottomDashBoard.consoleRect.set(padH - dp(4f), consoleTop, sidebarW - padH + dp(4f), consoleTop + footerHeight);
        } else {
            topDashBoard.headerCardRect.set(padH, topInset, w - padH, topInset + headerHeight - dp(6f));
            bottomDashBoard.consoleRect.set(padH - dp(4f), h - bottomInset - footerHeight,
                    w - padH + dp(4f), h - bottomInset + dp(4f));
        }

        float gearSz = dp(32f);
        topDashBoard.btnGear.set(topDashBoard.headerCardRect.right - gearSz - dp(8f),
                topDashBoard.headerCardRect.top + dp(8f),
                topDashBoard.headerCardRect.right - dp(8f),
                topDashBoard.headerCardRect.top + dp(8f) + gearSz);

        float topBound, bottomBound, leftBound, rightBound;
        if (isLandscape) {
            topBound = topInset;
            bottomBound = h - bottomInset;
            leftBound = sidebarW + padH;
            rightBound = w - padH;
        } else {
            topBound = topDashBoard.headerCardRect.bottom + dp(8f);
            bottomBound = bottomDashBoard.consoleRect.top - dp(8f);
            leftBound = padH;
            rightBound = w - padH;
        }

        GridGeometry geom = engine.getBoard().getGrid().getGeometry();
        geom.update(w, h, cfg.gridWidth, cfg.gridHeight, topBound, bottomBound, leftBound, rightBound);
        cellSize = geom.getCellSize();
        offsetX = geom.getOffsetX();
        offsetY = geom.getOffsetY();

        if (gridFlammeDrawables == null || gridFlammeDrawables.length != cfg.gridHeight
                || gridFlammeDrawables[0].length != cfg.gridWidth) {
            gridFlammeDrawables = new AnimatedGif[cfg.gridHeight][cfg.gridWidth];
        }

        float maxBoundsW = isLandscape ? sidebarW : w;
        float row2Bottom = isLandscape ? (bottomDashBoard.consoleRect.top + dp(6f) + (isSolo ? btnHeight : btnHeight * 2f + dp(4f)))
                : (h - bottomInset);
        float row2Top = row2Bottom - btnHeight;
        float row1Top = row2Top - btnHeight - dp(4f);
        float row1Bottom = row1Top + btnHeight;

        if (engine.isGameOver()) {
            bottomDashBoard.btnReplay.setEmpty();
            bottomDashBoard.btnEndTurn.setEmpty();
            bottomDashBoard.btnDiscovery.setEmpty();
            bottomDashBoard.btnDetectMine.setEmpty();
            bottomDashBoard.btnDebug.setEmpty();
            bottomDashBoard.btnReset.set(padH, row2Top, maxBoundsW - padH, row2Bottom);
        } else {
            if (!isSolo) {
                float midX = padH + (maxBoundsW - 2f * padH) * 0.5f;
                bottomDashBoard.btnReplay.set(padH, row1Top, midX - dp(4f), row1Bottom);
                bottomDashBoard.btnEndTurn.set(midX + dp(4f), row1Top, maxBoundsW - padH, row1Bottom);
            } else {
                bottomDashBoard.btnReplay.setEmpty();
                bottomDashBoard.btnEndTurn.setEmpty();
            }

            int activeBtns = (!cfg.blindMode ? 1 : 0) + (cfg.numMines > 0 ? 1 : 0) + (cfg.trialMode ? 2 : 0);
            bottomDashBoard.btnDiscovery.setEmpty();
            bottomDashBoard.btnDetectMine.setEmpty();
            bottomDashBoard.btnReset.setEmpty();
            bottomDashBoard.btnDebug.setEmpty();

            if (activeBtns > 0) {
                float bGap = dp(4f);
                float bWidth = (maxBoundsW - padH * 2f - (activeBtns - 1) * bGap) / activeBtns;
                float curLeft = padH;
                if (!cfg.blindMode) {
                    bottomDashBoard.btnDiscovery.set(curLeft, row2Top, curLeft + bWidth, row2Bottom);
                    curLeft += bWidth + bGap;
                }
                if (cfg.numMines > 0) {
                    bottomDashBoard.btnDetectMine.set(curLeft, row2Top, curLeft + bWidth, row2Bottom);
                    curLeft += bWidth + bGap;
                }
                if (cfg.trialMode) {
                    bottomDashBoard.btnReset.set(curLeft, row2Top, curLeft + bWidth, row2Bottom);
                    curLeft += bWidth + bGap;
                    bottomDashBoard.btnDebug.set(curLeft, row2Top, maxBoundsW - padH, row2Bottom);
                }
            }
        }

        countTextPaint.setTextSize(Math.max(sp(10f), cellSize * 0.55f));
        axisLabelPaint.setTextSize(Math.max(sp(10f), cellSize * 0.42f));
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        recomputeLayout(w, h);
    }

    @Override
    public WindowInsets onApplyWindowInsets(WindowInsets insets) {
        WindowInsets res = super.onApplyWindowInsets(insets);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            android.graphics.Insets sys = insets.getInsets(WindowInsets.Type.statusBars()
                    | WindowInsets.Type.displayCutout() | WindowInsets.Type.navigationBars());
            topSystemInset = sys.top;
            bottomSystemInset = sys.bottom;
        } else {
            topSystemInset = insets.getSystemWindowInsetTop();
            bottomSystemInset = insets.getSystemWindowInsetBottom();
        }
        recomputeLayout(getWidth(), getHeight());
        invalidate();
        return res;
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
        longPressHandler.removeCallbacks(longPressRunnable);
        isTouchActive = false;
        removeCallbacks(tickerRunnable);
        if (soundManager != null) {
            soundManager.release();
            soundManager = null;
        }
    }

    @Override
    protected void onVisibilityChanged(View changedView, int visibility) {
        super.onVisibilityChanged(changedView, visibility);
        if (visibility != VISIBLE) {
            longPressHandler.removeCallbacks(longPressRunnable);
            isTouchActive = false;
        }
        removeCallbacks(tickerRunnable);
        if (visibility == VISIBLE) post(tickerRunnable);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawColor(Color.parseColor("#F5E6CA"));
        if (engine == null) return;

        checkNewShotAudioAndEffects();

        long now = System.currentTimeMillis();
        int curP = engine.getCurrentPlayer();
        if (lastObservedPlayer != -1 && curP != lastObservedPlayer) {
            turnChangeAnimStartTime = now;
        }
        lastObservedPlayer = curP;

        int localIdx = (viewModel != null) ? viewModel.getLocalPlayerIndex() : -1;
        Drawable dashBg = getDashboardBgDrawable();

        boolean needsAnim = headerRenderer.draw(canvas, topDashBoard, engine, dashBg,
                localIdx, now, turnChangeAnimStartTime, headerStyle);

        if (cellSize <= 0f && getWidth() > 0 && getHeight() > 0) {
            recomputeLayout(getWidth(), getHeight());
        }

        GridGeometry geom = engine.getBoard().getGrid().getGeometry();
        if (cellSize > 0f) {
            gridRenderer.draw(canvas, engine, geom, getOceanAnimatedGif(), gridFlammeDrawables,
                    revealAllForDebug, now, gridStyle, this::createFreshAnimatedGif);

            boolean gameOver = engine.isGameOver();
            for (Ship ship : engine.getShipsMap().values()) {
                boolean isSunk = engine.isShipSunkAt(ship.startRow, ship.startCol);
                shipRenderer.drawShip(canvas, geom, ship, isSunk, revealAllForDebug, gameOver,
                        this::getShipGifDrawable, shipPaint);
            }

            animationManager.renderEffects(canvas, offsetX, offsetY, cellSize, now);
        }

        if (consoleRenderer.draw(canvas, bottomDashBoard, engine, dashBg, isDetectMineMode,
                revealAllForDebug, consoleBgPaint, consoleBezelPaint, lightOverlayPaint,
                btnMarineFillPaint, btnMarineBorderPaint, instrumentSymbolPaint,
                nameplateFillPaint, nameplateBorderPaint, nameplateTextPaint,
                getResources().getDisplayMetrics().density,
                getResources().getDisplayMetrics().scaledDensity)) {
            needsAnim = true;
        }

        if (needsAnim) postInvalidateOnAnimation();
    }

    private void checkNewShotAudioAndEffects() {
        if (engine == null) return;
        boolean silent = engine.getConfig().silent;
        if (soundManager != null) soundManager.setMuted(silent);

        if (engine.isGameOver() && !playedFinSound) {
            playedFinSound = true;
            if (soundManager != null) soundManager.playFin();
        }

        GameEngine.ShotResult lastRes = engine.getLastResult();
        if (lastRes != null && lastRes.isShot && lastRes != lastProcessedResult) {
            lastProcessedResult = lastRes;
            turnChangeAnimStartTime = System.currentTimeMillis();
            if (soundManager == null) soundManager = new SoundManager(getContext());
            soundManager.setMuted(silent);

            if (lastRes.outcome == GameEngine.Outcome.SUNK) {
                soundManager.playGlouglou();
                soundManager.playBoum();
                Ship ship = engine.getShipAt(lastRes.row, lastRes.col);
                if (ship != null) {
                    for (int i = 0; i < ship.length; i++) {
                        int r = ship.horizontal ? ship.startRow : ship.startRow + i;
                        int c = ship.horizontal ? ship.startCol + i : ship.startCol;
                        if (gridFlammeDrawables != null && r < gridFlammeDrawables.length && c < gridFlammeDrawables[r].length) {
                            gridFlammeDrawables[r][c] = null;
                        }
                        addEphemeralEffect(r, c, GameAnimation.TYPE_SPLASH, 1500L);
                    }
                }
                addEphemeralEffect(lastRes.row, lastRes.col, GameAnimation.TYPE_EXPLOSION, 1000L);
            } else if (lastRes.outcome == GameEngine.Outcome.MINE_DETECTED) {
                soundManager.playBeepBeepBeep();
                addEphemeralEffect(lastRes.row, lastRes.col, GameAnimation.TYPE_FLASH_GREEN_MINE, 1080L);
            } else if (lastRes.outcome == GameEngine.Outcome.HIT || lastRes.outcome == GameEngine.Outcome.MINE) {
                soundManager.playBoum();
                addEphemeralEffect(lastRes.row, lastRes.col, GameAnimation.TYPE_EXPLOSION, 1000L);
            } else if (lastRes.outcome == GameEngine.Outcome.WATER) {
                if (lastRes.message != null && lastRes.message.contains("échec")) soundManager.playBuzzer();
                else {
                    soundManager.playPlouf();
                    addEphemeralEffect(lastRes.row, lastRes.col, GameAnimation.TYPE_SPLASH, 1100L);
                }
            }
        }
    }

    private void addEphemeralEffect(int row, int col, int type, long durationMs) {
        if (row < 0 || col < 0 || engine == null) return;
        GridGeometry geom = engine.getBoard().getGrid().getGeometry();
        GridCoord disp = geom.toDisplay(row, col);
        long now = System.currentTimeMillis();

        if (type == GameAnimation.TYPE_FLASH_GREEN_MINE) {
            animationManager.addEffect(new GameAnimation(disp.row, disp.col, type, now, durationMs, null));
            return;
        }
        String gifName = (type == GameAnimation.TYPE_SPLASH) ? "remou" : "explosion";
        animationManager.addEffect(new GameAnimation(disp.row, disp.col, type, now, durationMs, createFreshAnimatedGif(gifName)));
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float x = event.getX();
        float y = event.getY();
        int action = event.getActionMasked();

        if (action == MotionEvent.ACTION_DOWN) {
            touchDownX = x;
            touchDownY = y;
            isLongPressHandled = false;
            isTouchActive = true;
            touchDownRow = -1;
            touchDownCol = -1;
            longPressHandler.removeCallbacks(longPressRunnable);
            if (engine != null && cellSize > 0f) {
                GridCoord m = engine.getBoard().getGrid().getGeometry().screenToModel(x, y);
                if (m != null) {
                    touchDownRow = m.row;
                    touchDownCol = m.col;
                    longPressHandler.postDelayed(longPressRunnable, 450L);
                }
            }
            return true;
        }
        if (action == MotionEvent.ACTION_MOVE) {
            if (Math.hypot(x - touchDownX, y - touchDownY) > dp(10f)) {
                longPressHandler.removeCallbacks(longPressRunnable);
            }
            return true;
        }
        if (action == MotionEvent.ACTION_CANCEL) {
            longPressHandler.removeCallbacks(longPressRunnable);
            isTouchActive = false;
            touchDownRow = -1;
            touchDownCol = -1;
            return true;
        }
        if (action == MotionEvent.ACTION_UP) {
            longPressHandler.removeCallbacks(longPressRunnable);
            isTouchActive = false;
            if (isLongPressHandled || engine == null) {
                touchDownRow = -1;
                touchDownCol = -1;
                return true;
            }
            touchDownRow = -1;
            touchDownCol = -1;

            if (topDashBoard.containsGear(x, y)) {
                if (optionsClickListener != null) optionsClickListener.onOpenGameOptions();
                return true;
            }

            int localIdx = (viewModel != null) ? viewModel.getLocalPlayerIndex() : -1;
            if (handleConsoleTouch(x, y, localIdx)) return true;

            GridCoord m = engine.getBoard().getGrid().getGeometry().screenToModel(x, y);
            if (m != null) {
                if (localIdx >= 0 && engine.getCurrentPlayer() != localIdx) {
                    Toast.makeText(getContext(), "C'est le tour de " + engine.getConfig().playerNames[engine.getCurrentPlayer()] + " !", Toast.LENGTH_SHORT).show();
                    return true;
                }
                Fire fire = new Fire(m.row, m.col);
                boolean wasDetectMode = isDetectMineMode;
                GameEngine.ShotResult res = wasDetectMode ? fire.executeDetectMine(engine) : fire.executeShoot(engine);
                isDetectMineMode = false;
                if (res != null && res.outcome != GameEngine.Outcome.ALREADY_REVEALED) {
                    saveStats();
                    if (viewModel != null) {
                        if (wasDetectMode) viewModel.sendDetectMine(m.row, m.col);
                        else viewModel.sendShoot(m.row, m.col);
                    }
                }
                if (engine.isGameOver()) recomputeLayout(getWidth(), getHeight());
                invalidate();
                return true;
            }
        }
        return super.onTouchEvent(event);
    }

    private boolean handleConsoleTouch(float x, float y, int localIdx) {
        if (bottomDashBoard.containsReplay(x, y)) {
            if (!checkLocalTurn(localIdx)) return true;
            if (engine.useReserveToReplay()) {
                if (viewModel != null) viewModel.sendReplay();
                invalidate();
            }
            return true;
        }
        if (bottomDashBoard.containsEndTurn(x, y)) {
            if (!checkLocalTurn(localIdx)) return true;
            if (engine.isAwaitingReserveChoice() && engine.countActivePlayers() > 1) {
                engine.endTurn();
                if (viewModel != null) viewModel.sendEndTurn();
                invalidate();
            }
            return true;
        }
        if (bottomDashBoard.containsDiscovery(x, y)) {
            if (!checkLocalTurn(localIdx)) return true;
            if (engine.executeDiscovery()) {
                if (viewModel != null) viewModel.sendDiscovery();
                invalidate();
            }
            return true;
        }
        if (bottomDashBoard.containsDetectMine(x, y)) {
            if (!checkLocalTurn(localIdx)) return true;
            isDetectMineMode = !isDetectMineMode;
            invalidate();
            return true;
        }
        if (bottomDashBoard.containsReset(x, y)) {
            engine.newGame();
            gridFlammeDrawables = new AnimatedGif[engine.getConfig().gridHeight][engine.getConfig().gridWidth];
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
        if (engine.getConfig().trialMode && bottomDashBoard.containsDebug(x, y)) {
            revealAllForDebug = !revealAllForDebug;
            invalidate();
            return true;
        }
        return false;
    }

    private boolean checkLocalTurn(int localIdx) {
        if (localIdx >= 0 && engine.getCurrentPlayer() != localIdx) {
            Toast.makeText(getContext(), "Attente du tour de " + engine.getConfig().playerNames[engine.getCurrentPlayer()], Toast.LENGTH_SHORT).show();
            return false;
        }
        return true;
    }
}