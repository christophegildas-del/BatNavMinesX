package com.example.batnavminesx.ui.home;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.batnavminesx.GameConfig;
import com.example.batnavminesx.GameViewModel;
import com.example.batnavminesx.R;
import com.example.batnavminesx.RenderView;

public class HomeFragment extends Fragment {

    private RenderView renderView;
    private long lastObservedVersion = -1L;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View root = inflater.inflate(R.layout.fragment_home, container, false);
        renderView = root.findViewById(R.id.render_view);

        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(renderView, (v, insets) -> {
            androidx.core.graphics.Insets bars = insets.getInsets(
                    androidx.core.view.WindowInsetsCompat.Type.statusBars()
                            | androidx.core.view.WindowInsetsCompat.Type.displayCutout());
            v.setPadding(v.getPaddingLeft(), bars.top, v.getPaddingRight(), v.getPaddingBottom());
            return insets;
        });
        androidx.core.view.ViewCompat.requestApplyInsets(renderView);

        GameViewModel viewModel = new ViewModelProvider(requireActivity()).get(GameViewModel.class);
        renderView.setViewModel(viewModel);
        renderView.setEngine(viewModel.getEngine(requireContext()));

        renderView.setOnOpenOptionsListener(() -> showGearMenuDialog(viewModel));

        viewModel.getConfigVersion().observe(getViewLifecycleOwner(), version -> {
            if (version == null) return;
            if (lastObservedVersion != -1L && version != lastObservedVersion && renderView != null) {
                renderView.setEngine(viewModel.getEngine(requireContext()));
            }
            lastObservedVersion = version;
        });

        return root;
    }

    private void showGameOptionsDialog(GameViewModel viewModel) {
        if (!isAdded()) return;
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_game_options, null);
        GameConfig cfg = GameConfig.load(requireContext());

        RadioGroup rgMode = dialogView.findViewById(R.id.dialog_rg_game_mode);
        View layoutBt = dialogView.findViewById(R.id.dialog_layout_bluetooth);
        View layoutP2 = dialogView.findViewById(R.id.dialog_layout_player_2);
        EditText etP1 = dialogView.findViewById(R.id.dialog_et_player_1);
        EditText etP2 = dialogView.findViewById(R.id.dialog_et_player_2);
        CheckBox cbTrial = dialogView.findViewById(R.id.dialog_cb_trial_mode);
        CheckBox cbSilent = dialogView.findViewById(R.id.dialog_cb_silent);
        CheckBox cbBlind = dialogView.findViewById(R.id.dialog_cb_blind_mode);
        CheckBox cbGridAxis = dialogView.findViewById(R.id.dialog_cb_grid_axis);

        if (cfg.playerNames != null && cfg.playerNames.length > 0) {
            etP1.setText(cfg.playerNames[0]);
        }
        if (cfg.playerNames != null && cfg.playerNames.length > 1) {
            etP2.setText(cfg.playerNames[1]);
        }

        if (cfg.numPlayers == 1) {
            rgMode.check(R.id.dialog_rb_mode_solo);
            layoutP2.setVisibility(View.GONE);
            layoutBt.setVisibility(View.GONE);
        } else if (viewModel.isBluetoothMode()) {
            rgMode.check(R.id.dialog_rb_mode_bluetooth);
            layoutP2.setVisibility(View.VISIBLE);
            layoutBt.setVisibility(View.VISIBLE);
        } else {
            rgMode.check(R.id.dialog_rb_mode_pass);
            layoutP2.setVisibility(View.VISIBLE);
            layoutBt.setVisibility(View.GONE);
        }

        cbTrial.setChecked(cfg.trialMode);
        cbSilent.setChecked(cfg.silent);
        if (cbBlind != null) cbBlind.setChecked(cfg.blindMode);
        if (cbGridAxis != null) cbGridAxis.setChecked(cfg.showGridAxis);

        rgMode.setOnCheckedChangeListener((group, checkedId) -> {
            boolean isBt = (checkedId == R.id.dialog_rb_mode_bluetooth);
            boolean isSolo = (checkedId == R.id.dialog_rb_mode_solo);

            layoutBt.setVisibility(isBt ? View.VISIBLE : View.GONE);
            layoutP2.setVisibility(isSolo ? View.GONE : View.VISIBLE);

            viewModel.setBluetoothMode(isBt);
        });

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setView(dialogView)
                .create();

        View btnCancel = dialogView.findViewById(R.id.dialog_btn_cancel);
        View btnSave = dialogView.findViewById(R.id.dialog_btn_action_save);

        if (btnCancel != null) {
            btnCancel.setOnClickListener(view -> dialog.dismiss());
        }

        if (btnSave != null) {
            btnSave.setOnClickListener(view -> {
                String p1 = etP1.getText().toString().trim();
                String p2 = etP2.getText().toString().trim();

                int checkedId = rgMode.getCheckedRadioButtonId();
                if (checkedId == R.id.dialog_rb_mode_solo) {
                    cfg.numPlayers = 1;
                    cfg.playerNames = new String[]{p1.isEmpty() ? "Joueur 1" : p1};
                } else {
                    cfg.numPlayers = 2;
                    cfg.playerNames = new String[]{p1.isEmpty() ? "Joueur 1" : p1, p2.isEmpty() ? "Joueur 2" : p2};
                }

                cfg.trialMode = cbTrial.isChecked();
                cfg.silent = cbSilent.isChecked();
                if (cbBlind != null) cfg.blindMode = cbBlind.isChecked();
                if (cbGridAxis != null) cfg.showGridAxis = cbGridAxis.isChecked();

                cfg.save(requireContext());
                viewModel.reloadGame(requireContext());
                Toast.makeText(requireContext(), "Options enregistrées", Toast.LENGTH_SHORT).show();
                dialog.dismiss();
            });
        }

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }
        dialog.show();
    }

    @Override
    public void onPause() {
        super.onPause();
        if (renderView != null) {
            renderView.saveStats();
        }
    }

    private void showGearMenuDialog(GameViewModel viewModel) {
        if (!isAdded()) return;
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_gear_menu, null);

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setView(dialogView)
                .create();

        dialogView.findViewById(R.id.menu_btn_options).setOnClickListener(v -> {
            dialog.dismiss();
            showGameOptionsDialog(viewModel);
        });

        dialogView.findViewById(R.id.menu_btn_help).setOnClickListener(v -> {
            dialog.dismiss();
            showHelpChoiceDialog();
        });

        dialogView.findViewById(R.id.menu_btn_about).setOnClickListener(v -> {
            dialog.dismiss();
            showAboutDialog();
        });

        dialogView.findViewById(R.id.menu_btn_close).setOnClickListener(v -> dialog.dismiss());

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }
        dialog.show();
    }

    private void showHelpChoiceDialog() {
        if (!isAdded()) return;
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_help_choice, null);

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setView(dialogView)
                .create();

        dialogView.findViewById(R.id.help_btn_quick).setOnClickListener(v -> {
            dialog.dismiss();
            showQuickHelpDialog();
        });

        dialogView.findViewById(R.id.help_btn_online).setOnClickListener(v -> {
            dialog.dismiss();
            showOnlineHelp();
        });

        dialogView.findViewById(R.id.help_btn_back).setOnClickListener(v -> dialog.dismiss());

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }
        dialog.show();
    }

    private void showQuickHelpDialog() {
        if (!isAdded()) return;
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_quick_help, null);

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setView(dialogView)
                .create();

        dialogView.findViewById(R.id.quick_help_btn_close).setOnClickListener(v -> dialog.dismiss());

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }
        dialog.show();
    }

    private void showOnlineHelp() {
        if (!isAdded()) return;
        try {
            String url = getString(R.string.help_online_url);
            android.content.Intent intent = new android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url));
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(requireContext(), "Impossible d'ouvrir le lien en ligne", Toast.LENGTH_SHORT).show();
        }
    }

    private void showAboutDialog() {
        if (!isAdded()) return;
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_about, null);

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setView(dialogView)
                .create();

        dialogView.findViewById(R.id.about_btn_close).setOnClickListener(v -> dialog.dismiss());

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }
        dialog.show();
    }
}