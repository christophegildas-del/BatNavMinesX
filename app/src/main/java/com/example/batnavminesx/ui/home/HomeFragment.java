package com.example.batnavminesx.ui.home;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.GridView;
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

import java.util.ArrayList;
import java.util.List;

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

        etP1.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        etP1.setTextSize(18f);
        etP1.setShadowLayer(4f, 2f, 2f, Color.rgb(124, 45, 18));

        etP2.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        etP2.setTextSize(18f);
        etP2.setShadowLayer(4f, 2f, 2f, Color.rgb(124, 45, 18));

        Button btnColor1 = dialogView.findViewById(R.id.dialog_btn_color_1);
        Button btnColor2 = dialogView.findViewById(R.id.dialog_btn_color_2);
        CheckBox cbTrial = dialogView.findViewById(R.id.dialog_cb_trial_mode);
        CheckBox cbSilent = dialogView.findViewById(R.id.dialog_cb_silent);
        CheckBox cbBlind = dialogView.findViewById(R.id.dialog_cb_blind_mode);
        CheckBox cbGridAxis = dialogView.findViewById(R.id.dialog_cb_grid_axis);

        final int[] colors = {
                cfg.playerColors != null && cfg.playerColors.length > 0 ? cfg.playerColors[0] : Color.rgb(14, 165, 233),
                cfg.playerColors != null && cfg.playerColors.length > 1 ? cfg.playerColors[1] : Color.rgb(220, 38, 38)
        };

        if (btnColor1 != null) {
            btnColor1.setBackgroundTintList(android.content.res.ColorStateList.valueOf(colors[0]));
            etP1.setTextColor(colors[0]);
            btnColor1.setOnClickListener(v -> {
                showColorPicker(newColor -> {
                    colors[0] = newColor;
                    btnColor1.setBackgroundTintList(android.content.res.ColorStateList.valueOf(newColor));
                    etP1.setTextColor(newColor);
                });
            });
        }

        if (btnColor2 != null) {
            btnColor2.setBackgroundTintList(android.content.res.ColorStateList.valueOf(colors[1]));
            etP2.setTextColor(colors[1]);
            btnColor2.setOnClickListener(v -> {
                showColorPicker(newColor -> {
                    colors[1] = newColor;
                    btnColor2.setBackgroundTintList(android.content.res.ColorStateList.valueOf(newColor));
                    etP2.setTextColor(newColor);
                });
            });
        }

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
                cfg.playerColors = colors;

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

    private interface OnColorSelectedListener {
        void onColorSelected(int color);
    }

    private void showColorPicker(OnColorSelectedListener listener) {
        if (!isAdded()) return;
        int[] palette = {
                Color.rgb(255, 225, 0),    // Jaune vif lumineux
                Color.rgb(255, 87, 34),    // Orange vif
                Color.rgb(239, 68, 68),    // Rouge vif
                Color.rgb(244, 63, 94),    // Rose / Magenta
                Color.rgb(168, 85, 247),   // Violet vif
                Color.rgb(99, 102, 241),   // Indigo
                Color.rgb(59, 130, 246),   // Bleu vif
                Color.rgb(14, 165, 233),   // Cyan
                Color.rgb(6, 182, 212),    // Cyan turquoise
                Color.rgb(16, 185, 129),   // Émeraude
                Color.rgb(34, 197, 94),    // Vert vif
                Color.rgb(132, 204, 22),   // Vert lime
                Color.rgb(255, 255, 255),  // Blanc
                Color.rgb(100, 116, 139),  // Gris acier
                Color.rgb(0, 0, 0)         // Noir
        };

        GridView gridView = new GridView(requireContext());
        gridView.setNumColumns(5);
        int pad = (int) dp(16f);
        gridView.setPadding(pad, pad, pad, pad);
        gridView.setVerticalSpacing(pad);
        gridView.setHorizontalSpacing(pad);

        List<Integer> colorsList = new ArrayList<>();
        for (int c : palette) colorsList.add(c);

        ArrayAdapter<Integer> adapter = new ArrayAdapter<Integer>(requireContext(), android.R.layout.simple_list_item_1, colorsList) {
            @NonNull
            @Override
            public View getView(int position, View convertView, @NonNull ViewGroup parent) {
                View view = new View(getContext());
                view.setLayoutParams(new GridView.LayoutParams(110, 110));
                Integer colorInt = getItem(position);
                int color = colorInt != null ? colorInt : Color.WHITE;

                android.graphics.drawable.GradientDrawable drawable = new android.graphics.drawable.GradientDrawable();
                drawable.setColor(color);
                drawable.setStroke(3, Color.BLACK); // Cadre noir
                drawable.setCornerRadius(8f);
                view.setBackground(drawable);
                return view;
            }
        };
        gridView.setAdapter(adapter);

        AlertDialog colorDialog = new AlertDialog.Builder(requireContext())
                .setTitle("Choisir une couleur")
                .setView(gridView)
                .setNegativeButton("Annuler", null)
                .create();

        gridView.setOnItemClickListener((parent, view, position, id) -> {
            int selectedColor = colorsList.get(position);
            listener.onColorSelected(selectedColor);
            colorDialog.dismiss();
        });

        colorDialog.show();
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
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