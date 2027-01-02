package com.example.batnavminesx.ui.notifications;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.batnavminesx.GameConfig;
import com.example.batnavminesx.GameEngine;
import com.example.batnavminesx.GameViewModel;
import com.example.batnavminesx.R;
import com.example.batnavminesx.databinding.FragmentNotificationsBinding;

public class NotificationsFragment extends Fragment {

    private FragmentNotificationsBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentNotificationsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        updateScoresUI();
    }

    @Override
    public void onResume() {
        super.onResume();
        updateScoresUI();
    }

    private void updateScoresUI() {
        if (binding == null || !isAdded()) return;

        GameViewModel viewModel = new ViewModelProvider(requireActivity()).get(GameViewModel.class);
        GameEngine engine = viewModel.getEngine(requireContext());
        if (engine == null) return;

        engine.updateTimers();
        GameConfig cfg = engine.getConfig();

        int p1Color = (cfg.playerColors != null && cfg.playerColors.length > 0) ? cfg.playerColors[0] : Color.rgb(14, 165, 233);
        int p2Color = (cfg.playerColors != null && cfg.playerColors.length > 1) ? cfg.playerColors[1] : Color.rgb(220, 38, 38);
        int neutralGray = Color.parseColor("#475569");

        // Joueur 1 (index 0)
        binding.tvP1Name.setText(cfg.playerNames[0]);
        binding.tvP1Name.setTextColor(p1Color);
        binding.tvP1Score.setText("Score : " + engine.getScore(0) + " pts  •  Réserve : " + engine.getReserve(0) + " coup(s)");

        if (engine.isPlayerEliminated(0)) {
            binding.tvP1Time.setText("Temps : ÉLIMINÉ (HORS TEMPS)");
        } else if (cfg.maxGameDurationSeconds > 0) {
            binding.tvP1Time.setText("Temps restant : " + engine.formatTime(engine.getPlayerRemainingTimeMs(0)));
        } else {
            binding.tvP1Time.setText("Temps de jeu : " + engine.formatTime(engine.getPlayerElapsedTimeMs(0)));
        }

        binding.tvP1ShotsMines.setText("Tirs effectués : " + engine.getShotsByPlayer(0)
                + "  •  Mines déclenchées : " + engine.getMinesHitByPlayer(0));

        // Joueur 2 (index 1)
        if (cfg.playerNames != null && cfg.playerNames.length > 1 && cfg.numPlayers > 1) {
            binding.cardP2.setVisibility(View.VISIBLE);
            binding.tvP2Name.setText(cfg.playerNames[1]);
            binding.tvP2Name.setTextColor(p2Color);
            binding.tvP2Score.setText("Score : " + engine.getScore(1) + " pts  •  Réserve : " + engine.getReserve(1) + " coup(s)");

            if (engine.isPlayerEliminated(1)) {
                binding.tvP2Time.setText("Temps : ÉLIMINÉ (HORS TEMPS)");
            } else if (cfg.maxGameDurationSeconds > 0) {
                binding.tvP2Time.setText("Temps restant : " + engine.formatTime(engine.getPlayerRemainingTimeMs(1)));
            } else {
                binding.tvP2Time.setText("Temps de jeu : " + engine.formatTime(engine.getPlayerElapsedTimeMs(1)));
            }

            binding.tvP2ShotsMines.setText("Tirs effectués : " + engine.getShotsByPlayer(1)
                    + "  •  Mines déclenchées : " + engine.getMinesHitByPlayer(1));
        } else {
            binding.cardP2.setVisibility(View.GONE);
        }

        // Fleet Legend with small colored disks
        String p1Name = (cfg.playerNames != null && cfg.playerNames.length > 0) ? cfg.playerNames[0] : "Joueur 1";
        binding.tvLegendText1.setText("HS par " + p1Name);
        binding.tvLegendText1.setTextColor(p1Color);
        binding.viewLegendDisk1.setBackgroundTintList(ColorStateList.valueOf(p1Color));
        binding.layoutLegendP1.setVisibility(View.VISIBLE);

        if (cfg.numPlayers > 1 && cfg.playerNames != null && cfg.playerNames.length > 1) {
            String p2Name = cfg.playerNames[1];
            binding.tvLegendText2.setText("HS par " + p2Name);
            binding.tvLegendText2.setTextColor(p2Color);
            binding.viewLegendDisk2.setBackgroundTintList(ColorStateList.valueOf(p2Color));
            binding.layoutLegendP2.setVisibility(View.VISIBLE);
        } else {
            binding.layoutLegendP2.setVisibility(View.GONE);
        }

        // Unified Global Disks (P1 sunk -> P2 sunk -> remaining gray)
        int p2NumSunk5 = (cfg.numPlayers > 1) ? engine.getShipsSunkByPlayerPerLength(1, 5) : 0;
        int p2NumSunk4 = (cfg.numPlayers > 1) ? engine.getShipsSunkByPlayerPerLength(1, 4) : 0;
        int p2NumSunk3 = (cfg.numPlayers > 1) ? engine.getShipsSunkByPlayerPerLength(1, 3) : 0;
        int p2NumSunk2 = (cfg.numPlayers > 1) ? engine.getShipsSunkByPlayerPerLength(1, 2) : 0;

        populateUnifiedDisks(binding.layoutGlobalDisks5, engine.getTotalShipsByLength(5), engine.getShipsSunkByPlayerPerLength(0, 5), p2NumSunk5, p1Color, p2Color, neutralGray);
        populateUnifiedDisks(binding.layoutGlobalDisks4, engine.getTotalShipsByLength(4), engine.getShipsSunkByPlayerPerLength(0, 4), p2NumSunk4, p1Color, p2Color, neutralGray);
        populateUnifiedDisks(binding.layoutGlobalDisks3, engine.getTotalShipsByLength(3), engine.getShipsSunkByPlayerPerLength(0, 3), p2NumSunk3, p1Color, p2Color, neutralGray);
        populateUnifiedDisks(binding.layoutGlobalDisks2, engine.getTotalShipsByLength(2), engine.getShipsSunkByPlayerPerLength(0, 2), p2NumSunk2, p1Color, p2Color, neutralGray);

        // Mines unified disks
        populateUnifiedMineDisks(binding.layoutGlobalDisksMines, engine, cfg, p1Color, p2Color, neutralGray);
    }

    private void populateUnifiedMineDisks(LinearLayout container, GameEngine engine, GameConfig cfg, int p1Color, int p2Color, int neutralColor) {
        if (container == null) return;
        container.removeAllViews();
        android.content.Context ctx = container.getContext();
        int sizeDp = (int) (18 * ctx.getResources().getDisplayMetrics().density);
        int marginDp = (int) (4 * ctx.getResources().getDisplayMetrics().density);

        int totalMines = cfg.numMines;
        int p1Detected = engine.getMinesDetectedByPlayer(0);
        int p1Hit = engine.getMinesHitByPlayer(0);
        int p2Detected = (cfg.numPlayers > 1) ? engine.getMinesDetectedByPlayer(1) : 0;
        int p2Hit = (cfg.numPlayers > 1) ? engine.getMinesHitByPlayer(1) : 0;

        for (int i = 0; i < totalMines; i++) {
            android.widget.FrameLayout frame = new android.widget.FrameLayout(ctx);
            LinearLayout.LayoutParams frameParams = new LinearLayout.LayoutParams(sizeDp, sizeDp);
            frameParams.rightMargin = marginDp;
            frame.setLayoutParams(frameParams);

            View disk = new View(ctx);
            android.widget.FrameLayout.LayoutParams diskParams = new android.widget.FrameLayout.LayoutParams(
                    android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                    android.widget.FrameLayout.LayoutParams.MATCH_PARENT
            );
            disk.setLayoutParams(diskParams);
            disk.setBackgroundResource(R.drawable.bg_score_disk);

            int diskColor;
            boolean isHit = false;

            if (i < p1Detected) {
                diskColor = p1Color;
            } else if (i < p1Detected + p1Hit) {
                diskColor = p1Color;
                isHit = true;
            } else if (i < p1Detected + p1Hit + p2Detected) {
                diskColor = p2Color;
            } else if (i < p1Detected + p1Hit + p2Detected + p2Hit) {
                diskColor = p2Color;
                isHit = true;
            } else {
                diskColor = neutralColor;
            }

            disk.setBackgroundTintList(ColorStateList.valueOf(diskColor));
            frame.addView(disk);

            if (isHit) {
                android.widget.ImageView xIcon = new android.widget.ImageView(ctx);
                android.widget.FrameLayout.LayoutParams xParams = new android.widget.FrameLayout.LayoutParams(
                        android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                        android.widget.FrameLayout.LayoutParams.MATCH_PARENT
                );
                xIcon.setLayoutParams(xParams);
                xIcon.setImageResource(R.drawable.ic_red_x);
                xIcon.setScaleType(android.widget.ImageView.ScaleType.CENTER);
                frame.addView(xIcon);
            }

            container.addView(frame);
        }
    }

    private void populateUnifiedDisks(LinearLayout container, int totalCount, int p1Count, int p2Count, int p1Color, int p2Color, int neutralColor) {
        if (container == null) return;
        container.removeAllViews();
        android.content.Context ctx = container.getContext();
        int sizeDp = (int) (18 * ctx.getResources().getDisplayMetrics().density);
        int marginDp = (int) (4 * ctx.getResources().getDisplayMetrics().density);

        for (int i = 0; i < totalCount; i++) {
            View disk = new View(ctx);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(sizeDp, sizeDp);
            params.rightMargin = marginDp;
            disk.setLayoutParams(params);
            disk.setBackgroundResource(R.drawable.bg_score_disk);

            if (i < p1Count) {
                disk.setBackgroundTintList(ColorStateList.valueOf(p1Color));
            } else if (i < p1Count + p2Count) {
                disk.setBackgroundTintList(ColorStateList.valueOf(p2Color));
            } else {
                disk.setBackgroundTintList(ColorStateList.valueOf(neutralColor));
            }
            container.addView(disk);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
