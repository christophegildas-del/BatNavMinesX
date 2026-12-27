package com.example.batnavminesx.ui.notifications;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.batnavminesx.GameConfig;
import com.example.batnavminesx.GameEngine;
import com.example.batnavminesx.GameViewModel;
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

        // Joueur 1 (index 0)
        binding.tvP1Name.setText(cfg.playerNames[0]);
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

        binding.tvP1Sunk5.setText(engine.getShipsSunkByPlayerPerLength(0, 5) + " / " + engine.getTotalShipsByLength(5) + " coulé(s)");
        binding.tvP1Sunk4.setText(engine.getShipsSunkByPlayerPerLength(0, 4) + " / " + engine.getTotalShipsByLength(4) + " coulé(s)");
        binding.tvP1Sunk3.setText(engine.getShipsSunkByPlayerPerLength(0, 3) + " / " + engine.getTotalShipsByLength(3) + " coulé(s)");
        binding.tvP1Sunk2.setText(engine.getShipsSunkByPlayerPerLength(0, 2) + " / " + engine.getTotalShipsByLength(2) + " coulé(s)");

        // Joueur 2 (index 1)
        if (cfg.playerNames != null && cfg.playerNames.length > 1 && cfg.numPlayers > 1) {
            binding.cardP2.setVisibility(View.VISIBLE);
            binding.tvP2Name.setText(cfg.playerNames[1]);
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

            binding.tvP2Sunk5.setText(engine.getShipsSunkByPlayerPerLength(1, 5) + " / " + engine.getTotalShipsByLength(5) + " coulé(s)");
            binding.tvP2Sunk4.setText(engine.getShipsSunkByPlayerPerLength(1, 4) + " / " + engine.getTotalShipsByLength(4) + " coulé(s)");
            binding.tvP2Sunk3.setText(engine.getShipsSunkByPlayerPerLength(1, 3) + " / " + engine.getTotalShipsByLength(3) + " coulé(s)");
            binding.tvP2Sunk2.setText(engine.getShipsSunkByPlayerPerLength(1, 2) + " / " + engine.getTotalShipsByLength(2) + " coulé(s)");
        } else {
            binding.cardP2.setVisibility(View.GONE);
        }

        // Flotte & Plateau
        binding.tvFleetRem5.setText(engine.getRemainingShipsByLength(5) + " / " + engine.getTotalShipsByLength(5) + " restant(s)");
        binding.tvFleetRem4.setText(engine.getRemainingShipsByLength(4) + " / " + engine.getTotalShipsByLength(4) + " restant(s)");
        binding.tvFleetRem3.setText(engine.getRemainingShipsByLength(3) + " / " + engine.getTotalShipsByLength(3) + " restant(s)");
        binding.tvFleetRem2.setText(engine.getRemainingShipsByLength(2) + " / " + engine.getTotalShipsByLength(2) + " restant(s)");

        int totalMinesHit = engine.getMinesHitByPlayer(0) + (cfg.numPlayers > 1 ? engine.getMinesHitByPlayer(1) : 0);
        int remainingMines = Math.max(0, cfg.numMines - totalMinesHit);
        binding.tvFleetMines.setText("Mines (1 case) :"
                + "\n  • Totales : " + cfg.numMines
                + "  • Déclenchées : " + totalMinesHit
                + "  • Masquées : " + remainingMines);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}