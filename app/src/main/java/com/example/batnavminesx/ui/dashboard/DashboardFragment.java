package com.example.batnavminesx.ui.dashboard;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.batnavminesx.GameConfig;
import com.example.batnavminesx.GameViewModel;
import com.example.batnavminesx.R;
import com.google.android.material.tabs.TabLayout;

public class DashboardFragment extends Fragment {

    private TabLayout tabLayoutSettings;
    private View containerTab1, containerTab2, containerTab3;

    private EditText etGridWidth, etGridHeight, etNumMines, etReserve, etMaxDuration;
    private EditText etShip5, etShip4, etShip3, etShip2;
    private EditText etScoreWater, etScoreHit, etScoreMine, etScoreDiscovery;
    private EditText etScoreSunk5, etScoreSunk4, etScoreSunk3, etScoreSunk2;
    private EditText etScoreMineDetected, etScoreMineDetectFailed;
    private CheckBox cbReplaySunk, cbRadar, cbBlind;

    private GameViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_dashboard, container, false);
        viewModel = new ViewModelProvider(requireActivity()).get(GameViewModel.class);

        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(v, (view, insets) -> {
            androidx.core.graphics.Insets bars = insets.getInsets(
                    androidx.core.view.WindowInsetsCompat.Type.statusBars()
                            | androidx.core.view.WindowInsetsCompat.Type.displayCutout());
            int topPad = Math.max(bars.top, (int) (12 * getResources().getDisplayMetrics().density));
            view.setPadding(view.getPaddingLeft(), topPad, view.getPaddingRight(), view.getPaddingBottom());
            return insets;
        });
        androidx.core.view.ViewCompat.requestApplyInsets(v);

        tabLayoutSettings = v.findViewById(R.id.tab_layout_settings);
        containerTab1 = v.findViewById(R.id.container_tab_1);
        containerTab2 = v.findViewById(R.id.container_tab_2);
        containerTab3 = v.findViewById(R.id.container_tab_3);

        if (tabLayoutSettings != null) {
            tabLayoutSettings.removeAllTabs();
            tabLayoutSettings.addTab(tabLayoutSettings.newTab().setText(R.string.tab_grid));
            tabLayoutSettings.addTab(tabLayoutSettings.newTab().setText(R.string.tab_fleet));
            tabLayoutSettings.addTab(tabLayoutSettings.newTab().setText(R.string.tab_score));

            tabLayoutSettings.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
                @Override
                public void onTabSelected(TabLayout.Tab tab) {
                    int pos = tab.getPosition();
                    if (containerTab1 != null) containerTab1.setVisibility(pos == 0 ? View.VISIBLE : View.GONE);
                    if (containerTab2 != null) containerTab2.setVisibility(pos == 1 ? View.VISIBLE : View.GONE);
                    if (containerTab3 != null) containerTab3.setVisibility(pos == 2 ? View.VISIBLE : View.GONE);
                }

                @Override public void onTabUnselected(TabLayout.Tab tab) {}
                @Override public void onTabReselected(TabLayout.Tab tab) {}
            });
        }

        etGridWidth = v.findViewById(R.id.et_grid_width);
        etGridHeight = v.findViewById(R.id.et_grid_height);
        etNumMines = v.findViewById(R.id.et_num_mines);
        etReserve = v.findViewById(R.id.et_reserve);
        etMaxDuration = v.findViewById(R.id.et_max_duration);
        etShip5 = v.findViewById(R.id.et_ship_5);
        etShip4 = v.findViewById(R.id.et_ship_4);
        etShip3 = v.findViewById(R.id.et_ship_3);
        etShip2 = v.findViewById(R.id.et_ship_2);

        etScoreWater = v.findViewById(R.id.et_score_water);
        etScoreHit = v.findViewById(R.id.et_score_hit);
        etScoreSunk5 = v.findViewById(R.id.et_score_sunk_5);
        etScoreSunk4 = v.findViewById(R.id.et_score_sunk_4);
        etScoreSunk3 = v.findViewById(R.id.et_score_sunk_3);
        etScoreSunk2 = v.findViewById(R.id.et_score_sunk_2);
        etScoreMine = v.findViewById(R.id.et_score_mine);
        etScoreMineDetected = v.findViewById(R.id.et_score_mine_detected);
        etScoreMineDetectFailed = v.findViewById(R.id.et_score_mine_detect_failed);
        etScoreDiscovery = v.findViewById(R.id.et_score_discovery);

        cbReplaySunk = v.findViewById(R.id.cb_replay_sunk);
        cbRadar = v.findViewById(R.id.cb_radar);
        cbBlind = v.findViewById(R.id.cb_blind);

        if (cbRadar != null && cbBlind != null) {
            cbRadar.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (isChecked) cbBlind.setChecked(false);
            });
            cbBlind.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (isChecked) cbRadar.setChecked(false);
            });
        }

        bindConfig(GameConfig.load(requireContext()));

        View.OnClickListener saveListener = view -> saveFromForm();
        View btnSave1 = v.findViewById(R.id.btn_save_tab_1);
        View btnSave2 = v.findViewById(R.id.btn_save_tab_2);
        View btnSave3 = v.findViewById(R.id.btn_save_tab_3);

        if (btnSave1 != null) btnSave1.setOnClickListener(saveListener);
        if (btnSave2 != null) btnSave2.setOnClickListener(saveListener);
        if (btnSave3 != null) btnSave3.setOnClickListener(saveListener);

        View.OnClickListener resetListener = view -> resetToDefaults();
        View btnReset1 = v.findViewById(R.id.btn_reset_tab_1);
        View btnReset2 = v.findViewById(R.id.btn_reset_tab_2);
        View btnReset3 = v.findViewById(R.id.btn_reset_tab_3);

        if (btnReset1 != null) btnReset1.setOnClickListener(resetListener);
        if (btnReset2 != null) btnReset2.setOnClickListener(resetListener);
        if (btnReset3 != null) btnReset3.setOnClickListener(resetListener);

        return v;
    }

    private void resetToDefaults() {
        GameConfig current = GameConfig.load(requireContext());
        GameConfig def = GameConfig.createDefault();

        // Preserve mode and player names when resetting game params
        def.numPlayers = current.numPlayers;
        def.playerNames = current.playerNames;
        def.silent = current.silent;
        def.trialMode = current.trialMode;

        def.save(requireContext());
        bindConfig(def);
        viewModel.reloadGame(requireContext());
        Toast.makeText(requireContext(), "Valeurs par défaut restaurées", Toast.LENGTH_SHORT).show();
    }

    private void bindConfig(GameConfig cfg) {
        etGridWidth.setText(String.valueOf(cfg.gridWidth));
        etGridHeight.setText(String.valueOf(cfg.gridHeight));
        etNumMines.setText(String.valueOf(cfg.numMines));
        etReserve.setText(String.valueOf(cfg.initialReserve));
        etMaxDuration.setText(String.valueOf(cfg.maxGameDurationSeconds));
        etShip5.setText(String.valueOf(cfg.shipFleet.getOrDefault(5, 0)));
        etShip4.setText(String.valueOf(cfg.shipFleet.getOrDefault(4, 0)));
        etShip3.setText(String.valueOf(cfg.shipFleet.getOrDefault(3, 0)));
        etShip2.setText(String.valueOf(cfg.shipFleet.getOrDefault(2, 0)));

        etScoreWater.setText(String.valueOf(cfg.scoreWater));
        etScoreHit.setText(String.valueOf(cfg.scoreHit));
        etScoreSunk5.setText(String.valueOf(cfg.getScoreSunkForLength(5)));
        etScoreSunk4.setText(String.valueOf(cfg.getScoreSunkForLength(4)));
        etScoreSunk3.setText(String.valueOf(cfg.getScoreSunkForLength(3)));
        etScoreSunk2.setText(String.valueOf(cfg.getScoreSunkForLength(2)));

        etScoreMine.setText(String.valueOf(cfg.scoreMine));
        etScoreMineDetected.setText(String.valueOf(cfg.scoreMineDetected));
        etScoreMineDetectFailed.setText(String.valueOf(cfg.scoreMineDetectFailed));
        etScoreDiscovery.setText(String.valueOf(cfg.scoreDiscovery));

        cbReplaySunk.setChecked(cfg.replayOnSunk);
        cbRadar.setChecked(cfg.radar);
        if (cbBlind != null) cbBlind.setChecked(cfg.blindMode);
    }

    private void saveFromForm() {
        try {
            GameConfig cfg = GameConfig.load(requireContext());

            cfg.gridWidth = clamp(Integer.parseInt(etGridWidth.getText().toString().trim()), 6, 25);
            cfg.gridHeight = clamp(Integer.parseInt(etGridHeight.getText().toString().trim()), 6, 25);
            cfg.gridSize = Math.max(cfg.gridWidth, cfg.gridHeight);
            cfg.numMines = Math.max(0, Integer.parseInt(etNumMines.getText().toString().trim()));
            cfg.initialReserve = Math.max(0, Integer.parseInt(etReserve.getText().toString().trim()));
            cfg.maxGameDurationSeconds = Math.max(0, Integer.parseInt(etMaxDuration.getText().toString().trim()));

            cfg.shipFleet.put(5, Math.max(0, Integer.parseInt(etShip5.getText().toString().trim())));
            cfg.shipFleet.put(4, Math.max(0, Integer.parseInt(etShip4.getText().toString().trim())));
            cfg.shipFleet.put(3, Math.max(0, Integer.parseInt(etShip3.getText().toString().trim())));
            cfg.shipFleet.put(2, Math.max(0, Integer.parseInt(etShip2.getText().toString().trim())));

            cfg.scoreWater = Integer.parseInt(etScoreWater.getText().toString().trim());
            cfg.scoreHit = Integer.parseInt(etScoreHit.getText().toString().trim());

            cfg.scoreSunkByLength.put(5, Integer.parseInt(etScoreSunk5.getText().toString().trim()));
            cfg.scoreSunkByLength.put(4, Integer.parseInt(etScoreSunk4.getText().toString().trim()));
            cfg.scoreSunkByLength.put(3, Integer.parseInt(etScoreSunk3.getText().toString().trim()));
            cfg.scoreSunkByLength.put(2, Integer.parseInt(etScoreSunk2.getText().toString().trim()));

            cfg.scoreMine = Integer.parseInt(etScoreMine.getText().toString().trim());
            cfg.scoreMineDetected = Integer.parseInt(etScoreMineDetected.getText().toString().trim());
            cfg.scoreMineDetectFailed = Integer.parseInt(etScoreMineDetectFailed.getText().toString().trim());
            cfg.scoreDiscovery = Integer.parseInt(etScoreDiscovery.getText().toString().trim());

            cfg.replayOnSunk = cbReplaySunk.isChecked();
            cfg.radar = cbRadar.isChecked();
            if (cbBlind != null) cfg.blindMode = cbBlind.isChecked();

            cfg.save(requireContext());
            viewModel.reloadGame(requireContext());
            Toast.makeText(requireContext(), "Paramètres enregistrés", Toast.LENGTH_SHORT).show();

            try {
                androidx.navigation.fragment.NavHostFragment.findNavController(this).navigate(R.id.navigation_home);
            } catch (Exception ignored) {}
        } catch (NumberFormatException e) {
            Toast.makeText(requireContext(), "Vérifie les valeurs numériques", Toast.LENGTH_SHORT).show();
        }
    }

    private int clamp(int val, int min, int max) {
        return Math.max(min, Math.min(max, val));
    }
}