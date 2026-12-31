package com.example.batnavminesx.ui.home;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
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
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.batnavminesx.GameConfig;
import com.example.batnavminesx.GameViewModel;
import com.example.batnavminesx.R;
import com.example.batnavminesx.RenderView;
import com.example.batnavminesx.bluetooth.BluetoothManagerService;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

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

        ViewCompat.setOnApplyWindowInsetsListener(renderView, (v, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.statusBars()
                            | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(v.getPaddingLeft(), bars.top, v.getPaddingRight(), v.getPaddingBottom());
            return insets;
        });
        ViewCompat.requestApplyInsets(renderView);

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

        etP1.setTypeface(Typeface.DEFAULT_BOLD);
        etP1.setTextSize(18f);
        etP1.setShadowLayer(4f, 2f, 2f, Color.rgb(124, 45, 18));

        etP2.setTypeface(Typeface.DEFAULT_BOLD);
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
            btnColor1.setBackgroundTintList(ColorStateList.valueOf(colors[0]));
            etP1.setTextColor(colors[0]);
            btnColor1.setOnClickListener(v -> showColorPicker(newColor -> {
                colors[0] = newColor;
                btnColor1.setBackgroundTintList(ColorStateList.valueOf(newColor));
                etP1.setTextColor(newColor);
            }));
        }

        if (btnColor2 != null) {
            btnColor2.setBackgroundTintList(ColorStateList.valueOf(colors[1]));
            etP2.setTextColor(colors[1]);
            btnColor2.setOnClickListener(v -> showColorPicker(newColor -> {
                colors[1] = newColor;
                btnColor2.setBackgroundTintList(ColorStateList.valueOf(newColor));
                etP2.setTextColor(newColor);
            }));
        }

        if (cfg.playerNames != null && cfg.playerNames.length > 0) etP1.setText(cfg.playerNames[0]);
        if (cfg.playerNames != null && cfg.playerNames.length > 1) etP2.setText(cfg.playerNames[1]);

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

        TextView tvBtStatus = dialogView.findViewById(R.id.dialog_tv_bt_status);
        Button btnBtHost = dialogView.findViewById(R.id.dialog_btn_bt_host);
        Button btnBtJoin = dialogView.findViewById(R.id.dialog_btn_bt_join);

        final AlertDialog[] dialogHolder = new AlertDialog[1];
        BluetoothManagerService btService = viewModel.getBluetoothService();

        viewModel.setBluetoothUiListener(new GameViewModel.BluetoothUiListener() {
            @Override
            public void onStateChanged(int state) {
                if (!isAdded() || tvBtStatus == null) return;
                switch (state) {
                    case BluetoothManagerService.STATE_NONE:
                        tvBtStatus.setText("Statut : ⚪ Déconnecté");
                        break;
                    case BluetoothManagerService.STATE_LISTEN:
                        tvBtStatus.setText("Statut : 🟡 En écoute (Hôte)...");
                        break;
                    case BluetoothManagerService.STATE_CONNECTING:
                        tvBtStatus.setText("Statut : 🟠 Connexion en cours...");
                        break;
                    case BluetoothManagerService.STATE_CONNECTED:
                        tvBtStatus.setText("Statut : 🟢 Connecté !");
                        break;
                }
            }

            @Override
            public void onDeviceConnected(String deviceName) {
                if (!isAdded()) return;
                if (tvBtStatus != null) tvBtStatus.setText("Statut : 🟢 Connecté à " + deviceName);
                Toast.makeText(requireContext(), "Connecté à " + deviceName, Toast.LENGTH_SHORT).show();
                if (dialogHolder[0] != null && dialogHolder[0].isShowing()) {
                    dialogHolder[0].dismiss();
                }
            }

            @Override
            public void onError(String errorMessage) {
                if (!isAdded()) return;
                if (tvBtStatus != null) tvBtStatus.setText("Statut : 🔴 " + errorMessage);
                Toast.makeText(requireContext(), errorMessage, Toast.LENGTH_SHORT).show();
            }
        });

        if (tvBtStatus != null) {
            int s = btService.getState();
            if (s == BluetoothManagerService.STATE_CONNECTED) tvBtStatus.setText("Statut : 🟢 Connecté !");
            else if (s == BluetoothManagerService.STATE_LISTEN) tvBtStatus.setText("Statut : 🟡 En écoute (Hôte)...");
            else tvBtStatus.setText("Statut : ⚪ Déconnecté");
        }

        if (btnBtHost != null) {
            btnBtHost.setOnClickListener(v -> {
                viewModel.setBluetoothMode(true);
                viewModel.setLocalPlayerIndex(0);
                btService.startServer();
                Toast.makeText(requireContext(), "Mode Hôte démarré. En attente de connexion...", Toast.LENGTH_SHORT).show();
            });
        }

        if (btnBtJoin != null) {
            btnBtJoin.setOnClickListener(v -> {
                viewModel.setBluetoothMode(true);
                viewModel.setLocalPlayerIndex(1);
                try {
                    BluetoothAdapter adapter = BluetoothAdapter.getDefaultAdapter();
                    if (adapter == null || !adapter.isEnabled()) {
                        Toast.makeText(requireContext(), "Le Bluetooth est désactivé", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    Set<BluetoothDevice> pairedDevices = adapter.getBondedDevices();
                    if (pairedDevices == null || pairedDevices.isEmpty()) {
                        Toast.makeText(requireContext(), "Aucun appareil Bluetooth appairé.", Toast.LENGTH_LONG).show();
                        return;
                    }

                    List<BluetoothDevice> deviceList = new ArrayList<>(pairedDevices);
                    List<String> deviceNames = new ArrayList<>();
                    for (BluetoothDevice d : deviceList) {
                        String name = "Appareil Inconnu";
                        try {
                            if (d.getName() != null) name = d.getName();
                        } catch (SecurityException ignored) {}
                        deviceNames.add(name + "\n" + d.getAddress());
                    }

                    new AlertDialog.Builder(requireContext())
                            .setTitle("Choisir l'Hôte")
                            .setItems(deviceNames.toArray(new String[0]), (dialogInterface, which) -> {
                                BluetoothDevice selectedDevice = deviceList.get(which);
                                viewModel.setBluetoothMode(true);
                                viewModel.setLocalPlayerIndex(1);
                                btService.connectToDevice(selectedDevice);
                                Toast.makeText(requireContext(), "Connexion à l'Hôte...", Toast.LENGTH_SHORT).show();
                            })
                            .setNegativeButton("Annuler", null)
                            .show();
                } catch (SecurityException e) {
                    Toast.makeText(requireContext(), "Erreur de permissions Bluetooth", Toast.LENGTH_SHORT).show();
                }
            });
        }

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setView(dialogView)
                .create();
        dialogHolder[0] = dialog;
        dialog.setOnDismissListener(d -> viewModel.setBluetoothUiListener(null));

        View btnCancel = dialogView.findViewById(R.id.dialog_btn_cancel);
        View btnSave = dialogView.findViewById(R.id.dialog_btn_action_save);

        if (btnCancel != null) btnCancel.setOnClickListener(view -> dialog.dismiss());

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
                Color.rgb(255, 225, 0), Color.rgb(255, 87, 34), Color.rgb(239, 68, 68),
                Color.rgb(244, 63, 94), Color.rgb(168, 85, 247), Color.rgb(99, 102, 241),
                Color.rgb(59, 130, 246), Color.rgb(14, 165, 233), Color.rgb(6, 182, 212),
                Color.rgb(16, 185, 129), Color.rgb(34, 197, 94), Color.rgb(132, 204, 22),
                Color.rgb(255, 255, 255), Color.rgb(100, 116, 139), Color.rgb(0, 0, 0)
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

                GradientDrawable drawable = new GradientDrawable();
                drawable.setColor(color);
                drawable.setStroke(3, Color.BLACK);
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
            listener.onColorSelected(colorsList.get(position));
            colorDialog.dismiss();
        });

        colorDialog.show();
    }

    private float dp(float v) { return v * getResources().getDisplayMetrics().density; }

    @Override
    public void onPause() {
        super.onPause();
        if (renderView != null) renderView.saveStats();
    }

    private void showGearMenuDialog(GameViewModel viewModel) {
        if (!isAdded()) return;
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_gear_menu, null);
        AlertDialog dialog = new AlertDialog.Builder(requireContext()).setView(dialogView).create();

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

        if (dialog.getWindow() != null) dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        dialog.show();
    }

    private void showHelpChoiceDialog() {
        if (!isAdded()) return;
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_help_choice, null);
        AlertDialog dialog = new AlertDialog.Builder(requireContext()).setView(dialogView).create();

        dialogView.findViewById(R.id.help_btn_quick).setOnClickListener(v -> {
            dialog.dismiss();
            showQuickHelpDialog();
        });
        dialogView.findViewById(R.id.help_btn_online).setOnClickListener(v -> {
            dialog.dismiss();
            showOnlineHelp();
        });
        dialogView.findViewById(R.id.help_btn_back).setOnClickListener(v -> dialog.dismiss());

        if (dialog.getWindow() != null) dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        dialog.show();
    }

    private void showQuickHelpDialog() {
        if (!isAdded()) return;
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_quick_help, null);
        AlertDialog dialog = new AlertDialog.Builder(requireContext()).setView(dialogView).create();
        dialogView.findViewById(R.id.quick_help_btn_close).setOnClickListener(v -> dialog.dismiss());
        if (dialog.getWindow() != null) dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        dialog.show();
    }

    private void showOnlineHelp() {
        if (!isAdded()) return;
        try {
            String url = getString(R.string.help_online_url);
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            Toast.makeText(requireContext(), "Impossible d'ouvrir le lien en ligne", Toast.LENGTH_SHORT).show();
        }
    }

    private void showAboutDialog() {
        if (!isAdded()) return;
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_about, null);
        AlertDialog dialog = new AlertDialog.Builder(requireContext()).setView(dialogView).create();
        dialogView.findViewById(R.id.about_btn_close).setOnClickListener(v -> dialog.dismiss());
        if (dialog.getWindow() != null) dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        dialog.show();
    }
}