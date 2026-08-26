package com.akn;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import rikka.shizuku.Shizuku;

public class MainActivity extends Activity {
    private static final int OVERLAY_PERMISSION_REQ_CODE = 1234;

    private View indicatorShizuku;
    private TextView tvShizukuStatus;
    private TextView tvShizukuDesc;
    private Button btnReqShizuku;
    private Button btnOpenShizukuApp;

    private View indicatorOverlay;
    private TextView tvOverlayStatus;
    private Button btnReqOverlay;

    private Button btnOpenMenu;
    private Button btnStartService;
    private Button btnStopService;
    private TextView tvConsoleOutput;

    private final Shizuku.OnRequestPermissionResultListener permissionResultListener =
            (requestCode, grantResult) -> {
                if (requestCode == ShizukuHelper.SHIZUKU_REQ_CODE) {
                    updateUiState();
                    if (grantResult == PackageManager.PERMISSION_GRANTED) {
                        if (tvConsoleOutput != null) {
                            tvConsoleOutput.setText("✅ Permiso ADB de Shizuku concedido correctamente.");
                        }
                        Toast.makeText(this, "Permiso ADB concedido", Toast.LENGTH_SHORT).show();
                    } else {
                        if (tvConsoleOutput != null) {
                            tvConsoleOutput.setText("❌ Permiso de Shizuku denegado.");
                        }
                        Toast.makeText(this, "Permiso denegado", Toast.LENGTH_SHORT).show();
                    }
                }
            };

    private final Shizuku.OnBinderReceivedListener binderReceivedListener = this::updateUiState;
    private final Shizuku.OnBinderDeadListener binderDeadListener = this::updateUiState;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initViews();
        setupListeners();
        registerShizukuListeners();
    }

    private void initViews() {
        indicatorShizuku = findViewById(R.id.indicator_shizuku);
        tvShizukuStatus = findViewById(R.id.tv_shizuku_status);
        tvShizukuDesc = findViewById(R.id.tv_shizuku_desc);
        btnReqShizuku = findViewById(R.id.btn_req_shizuku);
        btnOpenShizukuApp = findViewById(R.id.btn_open_shizuku_app);

        indicatorOverlay = findViewById(R.id.indicator_overlay);
        tvOverlayStatus = findViewById(R.id.tv_overlay_status);
        btnReqOverlay = findViewById(R.id.btn_req_overlay);

        btnOpenMenu = findViewById(R.id.OpenMenu);
        btnStartService = findViewById(R.id.start_service);
        btnStopService = findViewById(R.id.stop_service);
        tvConsoleOutput = findViewById(R.id.tv_console_output);
    }

    private void setupListeners() {
        if (btnReqShizuku != null) {
            btnReqShizuku.setOnClickListener(v -> {
                if (!ShizukuHelper.isShizukuInstalled(this)) {
                    openShizukuInPlayStore();
                } else if (!ShizukuHelper.isShizukuRunning()) {
                    openShizukuApp();
                    Toast.makeText(this, "Inicia el servicio en la app Shizuku primero", Toast.LENGTH_LONG).show();
                } else {
                    ShizukuHelper.requestPermission();
                }
            });
        }

        if (btnOpenShizukuApp != null) {
            btnOpenShizukuApp.setOnClickListener(v -> {
                if (ShizukuHelper.isShizukuInstalled(this)) {
                    openShizukuApp();
                } else {
                    openShizukuInPlayStore();
                }
            });
        }

        if (btnReqOverlay != null) {
            btnReqOverlay.setOnClickListener(v -> checkAndRequestOverlayPermission());
        }

        if (btnOpenMenu != null) {
            btnOpenMenu.setOnClickListener(v -> launchOverlayService());
        }

        if (btnStartService != null) {
            btnStartService.setOnClickListener(v -> launchOverlayService());
        }

        if (btnStopService != null) {
            btnStopService.setOnClickListener(v -> stopOverlayService());
        }
    }

    private void registerShizukuListeners() {
        try {
            Shizuku.addRequestPermissionResultListener(permissionResultListener);
            Shizuku.addBinderReceivedListenerSticky(binderReceivedListener);
            Shizuku.addBinderDeadListener(binderDeadListener);
        } catch (Throwable t) {
            t.printStackTrace();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateUiState();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try {
            Shizuku.removeRequestPermissionResultListener(permissionResultListener);
            Shizuku.removeBinderReceivedListener(binderReceivedListener);
            Shizuku.removeBinderDeadListener(binderDeadListener);
        } catch (Throwable t) {
            t.printStackTrace();
        }
    }

    private void updateUiState() {
        // Overlay permission status
        boolean hasOverlay = hasOverlayPermission();
        if (indicatorOverlay != null && tvOverlayStatus != null && btnReqOverlay != null) {
            if (hasOverlay) {
                indicatorOverlay.setBackgroundColor(Color.parseColor("#4ADE80"));
                tvOverlayStatus.setText("Permiso de Superposición: Concedido");
                tvOverlayStatus.setTextColor(Color.parseColor("#4ADE80"));
                btnReqOverlay.setEnabled(false);
                btnReqOverlay.setText("Permiso Concedido ✓");
            } else {
                indicatorOverlay.setBackgroundColor(Color.parseColor("#F87171"));
                tvOverlayStatus.setText("Permiso de Superposición: Requerido");
                tvOverlayStatus.setTextColor(Color.parseColor("#F87171"));
                btnReqOverlay.setEnabled(true);
                btnReqOverlay.setText("Conceder Permiso Flotante");
            }
        }

        // Shizuku status
        if (indicatorShizuku != null && tvShizukuStatus != null && btnReqShizuku != null && tvShizukuDesc != null) {
            boolean isInstalled = ShizukuHelper.isShizukuInstalled(this);
            boolean isRunning = ShizukuHelper.isShizukuRunning();
            boolean isGranted = ShizukuHelper.isPermissionGranted();

            if (!isInstalled) {
                indicatorShizuku.setBackgroundColor(Color.parseColor("#94A3B8"));
                tvShizukuStatus.setText("Shizuku: No Instalado");
                tvShizukuDesc.setText("Instala Shizuku para desbloquear comandos ADB en dispositivos No-Root.");
                btnReqShizuku.setText("Instalar Shizuku");
                if (btnOpenShizukuApp != null) btnOpenShizukuApp.setText("Ver en Play Store");
            } else if (!isRunning) {
                indicatorShizuku.setBackgroundColor(Color.parseColor("#FACC15"));
                tvShizukuStatus.setText("Shizuku: Servicio Detenido");
                tvShizukuDesc.setText("Shizuku está instalado pero no se ha iniciado. Inícialo vía ADB Inalámbrico.");
                btnReqShizuku.setText("Iniciar Shizuku");
                if (btnOpenShizukuApp != null) btnOpenShizukuApp.setText("Abrir Shizuku");
            } else if (!isGranted) {
                indicatorShizuku.setBackgroundColor(Color.parseColor("#FACC15"));
                tvShizukuStatus.setText("Shizuku: Permiso Pendiente");
                tvShizukuDesc.setText("El servicio Shizuku está activo. Pulsa para autorizar el acceso ADB.");
                btnReqShizuku.setText("Pedir Permiso ADB");
                btnReqShizuku.setEnabled(true);
                if (btnOpenShizukuApp != null) btnOpenShizukuApp.setText("Abrir Shizuku");
            } else {
                indicatorShizuku.setBackgroundColor(Color.parseColor("#4ADE80"));
                tvShizukuStatus.setText("Shizuku: Activo y Autorizado");
                tvShizukuDesc.setText("Ejecución de comandos ADB sin root habilitada correctamente.");
                btnReqShizuku.setText("Autorizado ✓");
                btnReqShizuku.setEnabled(false);
                if (btnOpenShizukuApp != null) btnOpenShizukuApp.setText("Abrir Shizuku");
            }
        }
    }

    private boolean hasOverlayPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            return Settings.canDrawOverlays(this);
        }
        return true;
    }

    private void checkAndRequestOverlayPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            Intent intent = new Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())
            );
            startActivityForResult(intent, OVERLAY_PERMISSION_REQ_CODE);
        } else {
            Toast.makeText(this, "El permiso de superposición ya está concedido", Toast.LENGTH_SHORT).show();
            updateUiState();
        }
    }

    private void launchOverlayService() {
        if (!hasOverlayPermission()) {
            Toast.makeText(this, "Primero concede el permiso de superposición", Toast.LENGTH_SHORT).show();
            checkAndRequestOverlayPermission();
            return;
        }

        Intent intent = new Intent(this, MenuService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent);
        } else {
            startService(intent);
        }
        if (tvConsoleOutput != null) {
            tvConsoleOutput.setText("🚀 Menú flotante iniciado. Puedes minimizarlo a burbuja o usar herramientas.");
        }
        Toast.makeText(this, "Menú Flotante Iniciado", Toast.LENGTH_SHORT).show();
    }

    private void stopOverlayService() {
        Intent intent = new Intent(this, MenuService.class);
        stopService(intent);
        if (tvConsoleOutput != null) {
            tvConsoleOutput.setText("Menú flotante detenido.");
        }
        Toast.makeText(this, "Menú Flotante Detenido", Toast.LENGTH_SHORT).show();
    }

    private void openShizukuApp() {
        Intent launchIntent = getPackageManager().getLaunchIntentForPackage("moe.shizuku.privileged.api");
        if (launchIntent != null) {
            startActivity(launchIntent);
        } else {
            openShizukuInPlayStore();
        }
    }

    private void openShizukuInPlayStore() {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=moe.shizuku.privileged.api")));
        } catch (Exception e) {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api")));
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == OVERLAY_PERMISSION_REQ_CODE) {
            updateUiState();
            if (hasOverlayPermission()) {
                launchOverlayService();
            }
        }
    }
}
