package com.example.batnavminesx.ui.home;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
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
import com.example.batnavminesx.network.NetworkTransport;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class HomeFragment extends Fragment {

    private RenderView renderView;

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
            if (renderView != null) {
                renderView.setEngine(viewModel.getEngine(requireContext()));
            }
        });

        return root;
    }

    private void showGameOptionsDialog(GameViewModel viewModel) {
        if (!isAdded()) return;
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_game_options, null);
        GameConfig cfg = (viewModel != null && viewModel.getEngine(requireContext()) != null)
                ? viewModel.getEngine(requireContext()).getConfig()
                : GameConfig.load(requireContext());

        RadioGroup rgMode = dialogView.findViewById(R.id.dialog_rg_game_mode);
        View layoutBt = dialogView.findViewById(R.id.dialog_layout_bluetooth);
        View layoutOnline = dialogView.findViewById(R.id.dialog_layout_online);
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
        CheckBox cbSilent = dialogView.findViewById(R.id.dialog_cb_silent);
        CheckBox cbGridAxis = dialogView.findViewById(R.id.dialog_cb_grid_axis);

        final int[] colors = {
                cfg.playerColors != null && cfg.playerColors.length > 0 ? cfg.playerColors[0] : Color.rgb(14, 165, 233),
                cfg.playerColors != null && cfg.playerColors.length > 1 ? cfg.playerColors[1] : Color.rgb(220, 38, 38)
        };

        View layoutColor1 = dialogView.findViewById(R.id.dialog_layout_color_1);
        View tvPalette1 = dialogView.findViewById(R.id.dialog_tv_palette_1);
        View layoutColor2 = dialogView.findViewById(R.id.dialog_layout_color_2);
        View tvPalette2 = dialogView.findViewById(R.id.dialog_tv_palette_2);

        View.OnClickListener color1Listener = v -> showColorPicker(newColor -> {
            colors[0] = newColor;
            if (btnColor1 != null) btnColor1.setBackgroundTintList(ColorStateList.valueOf(newColor));
            etP1.setTextColor(newColor);
        });

        View.OnClickListener color2Listener = v -> showColorPicker(newColor -> {
            colors[1] = newColor;
            if (btnColor2 != null) btnColor2.setBackgroundTintList(ColorStateList.valueOf(newColor));
            etP2.setTextColor(newColor);
        });

        if (btnColor1 != null) {
            btnColor1.setBackgroundTintList(ColorStateList.valueOf(colors[0]));
            etP1.setTextColor(colors[0]);
            btnColor1.setOnClickListener(color1Listener);
        }
        if (layoutColor1 != null) layoutColor1.setOnClickListener(color1Listener);
        if (tvPalette1 != null) tvPalette1.setOnClickListener(color1Listener);

        if (btnColor2 != null) {
            btnColor2.setBackgroundTintList(ColorStateList.valueOf(colors[1]));
            etP2.setTextColor(colors[1]);
            btnColor2.setOnClickListener(color2Listener);
        }
        if (layoutColor2 != null) layoutColor2.setOnClickListener(color2Listener);
        if (tvPalette2 != null) tvPalette2.setOnClickListener(color2Listener);

        if (cfg.playerNames != null && cfg.playerNames.length > 0) etP1.setText(cfg.playerNames[0]);
        if (cfg.playerNames != null && cfg.playerNames.length > 1) etP2.setText(cfg.playerNames[1]);

        TextView tvOnlineStatus = dialogView.findViewById(R.id.dialog_tv_online_status);
        Button btnOnlineCreate = dialogView.findViewById(R.id.dialog_btn_online_create);
        TextView tvRoomCode = dialogView.findViewById(R.id.dialog_tv_room_code);
        EditText etRoomCode = dialogView.findViewById(R.id.dialog_et_room_code);
        Button btnOnlineJoin = dialogView.findViewById(R.id.dialog_btn_online_join);
        Button btnOnlineDisconnect = dialogView.findViewById(R.id.dialog_btn_online_disconnect);

        TextView tvBtStatus = dialogView.findViewById(R.id.dialog_tv_bt_status);
        Button btnBtHost = dialogView.findViewById(R.id.dialog_btn_bt_host);
        Button btnBtJoin = dialogView.findViewById(R.id.dialog_btn_bt_join);

        String currentCode = viewModel.getCurrentRoomCode();
        boolean hasRoom = (currentCode != null);
        if (tvRoomCode != null) {
            tvRoomCode.setText(hasRoom ? getString(R.string.room_code_prefix, currentCode) : getString(R.string.room_code_prefix, "—"));
        }
        if (btnOnlineCreate != null) btnOnlineCreate.setVisibility(hasRoom ? View.GONE : View.VISIBLE);
        if (etRoomCode != null) etRoomCode.setVisibility(hasRoom ? View.GONE : View.VISIBLE);
        if (btnOnlineJoin != null) btnOnlineJoin.setVisibility(hasRoom ? View.GONE : View.VISIBLE);
        if (btnOnlineDisconnect != null) btnOnlineDisconnect.setVisibility(hasRoom ? View.VISIBLE : View.GONE);

        if (cfg.numPlayers == 1) {
            rgMode.check(R.id.dialog_rb_mode_solo);
            layoutP2.setVisibility(View.GONE);
            layoutBt.setVisibility(View.GONE);
            if (layoutOnline != null) layoutOnline.setVisibility(View.GONE);
        } else if (viewModel.isOnlineMode()) {
            rgMode.check(R.id.dialog_rb_mode_online);
            layoutP2.setVisibility(View.VISIBLE);
            layoutBt.setVisibility(View.GONE);
            if (layoutOnline != null) layoutOnline.setVisibility(View.VISIBLE);
        } else if (viewModel.isBluetoothMode()) {
            rgMode.check(R.id.dialog_rb_mode_bluetooth);
            layoutP2.setVisibility(View.VISIBLE);
            layoutBt.setVisibility(View.VISIBLE);
            if (layoutOnline != null) layoutOnline.setVisibility(View.GONE);
        } else {
            rgMode.check(R.id.dialog_rb_mode_pass);
            layoutP2.setVisibility(View.VISIBLE);
            layoutBt.setVisibility(View.GONE);
            if (layoutOnline != null) layoutOnline.setVisibility(View.GONE);
        }

        cbSilent.setChecked(cfg.silent);
        if (cbGridAxis != null) cbGridAxis.setChecked(cfg.showGridAxis);

        rgMode.setOnCheckedChangeListener((group, checkedId) -> {
            boolean isBt = (checkedId == R.id.dialog_rb_mode_bluetooth);
            boolean isOnline = (checkedId == R.id.dialog_rb_mode_online);
            boolean isSolo = (checkedId == R.id.dialog_rb_mode_solo);

            layoutBt.setVisibility(isBt ? View.VISIBLE : View.GONE);
            if (layoutOnline != null) layoutOnline.setVisibility(isOnline ? View.VISIBLE : View.GONE);
            layoutP2.setVisibility(isSolo ? View.GONE : View.VISIBLE);

            if (isBt) {
                viewModel.setBluetoothMode(true);
            } else if (!isOnline) {
                viewModel.disconnectRemote();
            }
        });

        final AlertDialog[] dialogHolder = new AlertDialog[1];
        BluetoothManagerService btService = viewModel.getBluetoothService();

        viewModel.setBluetoothUiListener(new GameViewModel.BluetoothUiListener() {
            @Override
            public void onStateChanged(int state) {
                if (!isAdded()) return;
                String label;
                switch (state) {
                    case NetworkTransport.STATE_LISTEN:
                        label = getString(R.string.status_listening);
                        break;
                    case NetworkTransport.STATE_CONNECTING:
                        label = getString(R.string.status_connecting);
                        break;
                    case NetworkTransport.STATE_CONNECTED:
                        label = getString(R.string.status_connected);
                        break;
                    case NetworkTransport.STATE_NONE:
                    default:
                        label = getString(R.string.status_disconnected);
                        break;
                }
                if (tvBtStatus != null && viewModel.isBluetoothMode()) tvBtStatus.setText(label);
                if (tvOnlineStatus != null && viewModel.isOnlineMode()) tvOnlineStatus.setText(label);
            }

            @Override
            public void onDeviceConnected(String deviceName) {
                if (!isAdded()) return;
                String connectedText = getString(R.string.status_connected_to, deviceName);
                if (tvBtStatus != null && viewModel.isBluetoothMode()) tvBtStatus.setText(connectedText);
                if (tvOnlineStatus != null && viewModel.isOnlineMode()) tvOnlineStatus.setText(connectedText);
                Toast.makeText(requireContext(), getString(R.string.status_connected_to, deviceName), Toast.LENGTH_SHORT).show();
                if (dialogHolder[0] != null && dialogHolder[0].isShowing()) {
                    dialogHolder[0].dismiss();
                }
            }

            @Override
            public void onError(String errorMessage) {
                if (!isAdded()) return;
                String errText = getString(R.string.status_error, errorMessage);
                if (tvBtStatus != null && viewModel.isBluetoothMode()) tvBtStatus.setText(errText);
                if (tvOnlineStatus != null && viewModel.isOnlineMode()) tvOnlineStatus.setText(errText);
                Toast.makeText(requireContext(), errorMessage, Toast.LENGTH_SHORT).show();
            }
        });

        if (tvBtStatus != null) {
            int s = btService.getState();
            if (viewModel.isBluetoothMode() && s == BluetoothManagerService.STATE_CONNECTED) {
                tvBtStatus.setText(getString(R.string.status_connected));
            } else if (viewModel.isBluetoothMode() && s == BluetoothManagerService.STATE_LISTEN) {
                tvBtStatus.setText(getString(R.string.status_listening));
            } else {
                tvBtStatus.setText(getString(R.string.status_disconnected));
            }
        }

        if (tvOnlineStatus != null) {
            int s = viewModel.getFirebaseRoomService().getState();
            if (viewModel.isOnlineMode() && s == NetworkTransport.STATE_CONNECTED) {
                tvOnlineStatus.setText(getString(R.string.status_connected));
            } else if (viewModel.isOnlineMode() && s == NetworkTransport.STATE_LISTEN) {
                tvOnlineStatus.setText(getString(R.string.status_waiting_player));
            } else {
                tvOnlineStatus.setText(getString(R.string.status_disconnected));
            }
        }

        if (btnOnlineCreate != null) {
            btnOnlineCreate.setOnClickListener(v -> viewModel.startOnlineHost(code -> {
                if (!isAdded()) return;
                if (tvRoomCode != null) tvRoomCode.setText(getString(R.string.room_code_prefix, code));
                btnOnlineCreate.setVisibility(View.GONE);
                if (etRoomCode != null) etRoomCode.setVisibility(View.GONE);
                if (btnOnlineJoin != null) btnOnlineJoin.setVisibility(View.GONE);
                if (btnOnlineDisconnect != null) btnOnlineDisconnect.setVisibility(View.VISIBLE);
                Toast.makeText(requireContext(), getString(R.string.toast_room_created, code), Toast.LENGTH_SHORT).show();
            }));
        }

        if (btnOnlineJoin != null) {
            btnOnlineJoin.setOnClickListener(v -> {
                String code = etRoomCode != null ? etRoomCode.getText().toString().trim() : "";
                if (code.isEmpty()) {
                    Toast.makeText(requireContext(), getString(R.string.toast_enter_room_code), Toast.LENGTH_SHORT).show();
                    return;
                }
                viewModel.joinOnlineRoom(code);
                if (btnOnlineCreate != null) btnOnlineCreate.setVisibility(View.GONE);
                if (etRoomCode != null) etRoomCode.setVisibility(View.GONE);
                btnOnlineJoin.setVisibility(View.GONE);
                if (btnOnlineDisconnect != null) btnOnlineDisconnect.setVisibility(View.VISIBLE);
                Toast.makeText(requireContext(), getString(R.string.toast_connecting_room, code), Toast.LENGTH_SHORT).show();
            });
        }

        if (btnOnlineDisconnect != null) {
            btnOnlineDisconnect.setOnClickListener(v -> {
                viewModel.disconnectRemote(requireContext());
                if (tvRoomCode != null) tvRoomCode.setText(getString(R.string.room_code_prefix, "—"));
                if (btnOnlineCreate != null) btnOnlineCreate.setVisibility(View.VISIBLE);
                if (etRoomCode != null) etRoomCode.setVisibility(View.VISIBLE);
                if (btnOnlineJoin != null) btnOnlineJoin.setVisibility(View.VISIBLE);
                btnOnlineDisconnect.setVisibility(View.GONE);
                if (tvOnlineStatus != null) tvOnlineStatus.setText(getString(R.string.status_disconnected));
                Toast.makeText(requireContext(), getString(R.string.toast_room_disconnected), Toast.LENGTH_SHORT).show();
            });
        }

        if (btnBtHost != null) {
            btnBtHost.setOnClickListener(v -> {
                viewModel.setBluetoothMode(true);
                viewModel.setLocalPlayerIndex(0);
                btService.startServer();
                Toast.makeText(requireContext(), getString(R.string.toast_host_started), Toast.LENGTH_SHORT).show();
            });
        }

        if (btnBtJoin != null) {
            btnBtJoin.setOnClickListener(v -> {
                viewModel.setBluetoothMode(true);
                viewModel.setLocalPlayerIndex(1);
                try {
                    BluetoothManager bluetoothManager = requireContext().getSystemService(BluetoothManager.class);
                    BluetoothAdapter adapter = bluetoothManager != null ? bluetoothManager.getAdapter() : null;
                    if (adapter == null || !adapter.isEnabled()) {
                        Toast.makeText(requireContext(), getString(R.string.toast_bluetooth_disabled), Toast.LENGTH_SHORT).show();
                        return;
                    }
                    Set<BluetoothDevice> pairedDevices = adapter.getBondedDevices();
                    if (pairedDevices == null || pairedDevices.isEmpty()) {
                        Toast.makeText(requireContext(), getString(R.string.toast_no_paired_devices), Toast.LENGTH_LONG).show();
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
                            .setTitle(getString(R.string.dialog_choose_host_title))
                            .setItems(deviceNames.toArray(new String[0]), (dialogInterface, which) -> {
                                BluetoothDevice selectedDevice = deviceList.get(which);
                                viewModel.setBluetoothMode(true);
                                viewModel.setLocalPlayerIndex(1);
                                btService.connectToDevice(selectedDevice);
                                Toast.makeText(requireContext(), getString(R.string.toast_connecting_host), Toast.LENGTH_SHORT).show();
                            })
                            .setNegativeButton(android.R.string.cancel, null)
                            .show();
                } catch (SecurityException e) {
                    Toast.makeText(requireContext(), getString(R.string.toast_bt_permission_error), Toast.LENGTH_SHORT).show();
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
                    cfg.playerNames = new String[]{
                            p1.isEmpty() ? "Joueur 1" : p1,
                            p2.isEmpty() ? "Joueur 2" : p2
                    };
                }

                cfg.silent = cbSilent.isChecked();
                if (cbGridAxis != null) cfg.showGridAxis = cbGridAxis.isChecked();
                cfg.playerColors = colors;

                cfg.save(requireContext());
                viewModel.reloadGame(requireContext());
                Toast.makeText(requireContext(), getString(R.string.toast_options_saved), Toast.LENGTH_SHORT).show();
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

        final int swatchSize = (int) dp(52f);
        final int pad = (int) dp(16f);
        final int spacing = (int) dp(10f);

        GridView gridView = new GridView(requireContext());
        gridView.setNumColumns(5);
        gridView.setBackgroundColor(Color.WHITE);
        gridView.setPadding(pad, pad, pad, pad);
        gridView.setVerticalSpacing(spacing);
        gridView.setHorizontalSpacing(spacing);
        gridView.setGravity(Gravity.CENTER);

        List<Integer> colorsList = new ArrayList<>();
        for (int c : palette) colorsList.add(c);

        ArrayAdapter<Integer> adapter = new ArrayAdapter<Integer>(requireContext(), android.R.layout.simple_list_item_1, colorsList) {
            @NonNull
            @Override
            public View getView(int position, View convertView, @NonNull ViewGroup parent) {
                View view = (convertView != null) ? convertView : new View(getContext());
                view.setLayoutParams(new GridView.LayoutParams(swatchSize, swatchSize));
                Integer colorInt = getItem(position);
                int color = colorInt != null ? colorInt : Color.WHITE;

                GradientDrawable drawable = new GradientDrawable();
                drawable.setColor(color);
                drawable.setStroke((int) dp(2f), Color.BLACK);
                drawable.setCornerRadius(dp(8f));
                view.setBackground(drawable);
                return view;
            }
        };
        gridView.setAdapter(adapter);

        AlertDialog colorDialog = new AlertDialog.Builder(requireContext())
                .setTitle(R.string.dialog_choose_color_title)
                .setView(gridView)
                .setNegativeButton(android.R.string.cancel, null)
                .create();

        gridView.setOnItemClickListener((parent, view, position, id) -> {
            listener.onColorSelected(colorsList.get(position));
            colorDialog.dismiss();
        });

        colorDialog.setOnShowListener(d -> {
            if (colorDialog.getWindow() != null) {
                colorDialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.WHITE));
            }
        });

        colorDialog.show();
    }

    @SuppressWarnings("SameParameterValue")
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

    @SuppressWarnings("deprecation")
    private void showAboutDialog() {
        if (!isAdded()) return;
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_about, null);
        AlertDialog dialog = new AlertDialog.Builder(requireContext()).setView(dialogView).create();

        TextView tvVersion = dialogView.findViewById(R.id.about_tv_version);
        if (tvVersion != null) {
            String versionName = "0.1";
            long versionCode = 1;
            try {
                PackageInfo pInfo = requireContext().getPackageManager().getPackageInfo(requireContext().getPackageName(), 0);
                if (pInfo.versionName != null && !pInfo.versionName.isEmpty()) {
                    versionName = pInfo.versionName;
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    versionCode = pInfo.getLongVersionCode();
                } else {
                    versionCode = pInfo.versionCode;
                }
            } catch (PackageManager.NameNotFoundException ignored) {}
            tvVersion.setText("BatNavMinesX v" + versionName + "." + versionCode);
        }

        dialogView.findViewById(R.id.about_btn_close).setOnClickListener(v -> dialog.dismiss());
        if (dialog.getWindow() != null) dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        dialog.show();
    }
}