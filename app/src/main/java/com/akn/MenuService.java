package com.akn;

import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

public class MenuService extends Service {
    private static final String TAG = "MenuService";
    private static final String CHANNEL_ID = "JI3_MENU_SERVICE_CHANNEL";
    private static final int NOTIFICATION_ID = 1001;

    private WindowManager windowManager;
    private View floatingMenuView;
    private View floatingBubbleView;
    private WindowManager.LayoutParams menuParams;
    private WindowManager.LayoutParams bubbleParams;
    private Handler mainHandler;

    private boolean isMenuShowing = false;
    private boolean isBubbleShowing = false;

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        mainHandler = new Handler(Looper.getMainLooper());
        windowManager = (WindowManager) getSystemService(Context.WINDOW_SERVICE);

        createNotificationChannel();
        try {
            startForeground(NOTIFICATION_ID, buildForegroundNotification());
        } catch (Exception e) {
            Log.e(TAG, "Error starting foreground service", e);
        }

        setupFloatingViews();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Floating Menu Service",
                    NotificationManager.IMPORTANCE_LOW
            );
            channel.setDescription("Running JI3 floating overlay menu");
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    private Notification buildForegroundNotification() {
        Intent notificationIntent = new Intent(this, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                this,
                0,
                notificationIntent,
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ? PendingIntent.FLAG_IMMUTABLE : 0
        );

        Notification.Builder builder;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            builder = new Notification.Builder(this, CHANNEL_ID);
        } else {
            builder = new Notification.Builder(this);
        }

        return builder.setContentTitle("Proxy X Menu Flotante")
                .setContentText("Toca para abrir la aplicación")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentIntent(pendingIntent)
                .build();
    }

    @SuppressLint("InflateParams")
    private void setupFloatingViews() {
        try {
            LayoutInflater inflater = LayoutInflater.from(this);
            floatingMenuView = inflater.inflate(R.layout.layout_floating_menu, null);
            floatingBubbleView = inflater.inflate(R.layout.layout_floating_bubble, null);

            int layoutFlag;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                layoutFlag = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
            } else {
                layoutFlag = WindowManager.LayoutParams.TYPE_PHONE;
            }

            // Menu Window Layout
            menuParams = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    layoutFlag,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    PixelFormat.TRANSLUCENT
            );
            menuParams.gravity = Gravity.CENTER;
            menuParams.x = 0;
            menuParams.y = 0;

            // Bubble Window Layout
            bubbleParams = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    layoutFlag,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    PixelFormat.TRANSLUCENT
            );
            bubbleParams.gravity = Gravity.TOP | Gravity.START;
            bubbleParams.x = 40;
            bubbleParams.y = 300;

            initMenuListeners();
            initBubbleListeners();

            windowManager.addView(floatingMenuView, menuParams);
            isMenuShowing = true;
            isBubbleShowing = false;
        } catch (Exception e) {
            Log.e(TAG, "Error displaying floating menu window", e);
            Toast.makeText(this, "Error mostrando menú flotante: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private void initMenuListeners() {
        if (floatingMenuView == null) return;

        View header = floatingMenuView.findViewById(R.id.header_layout);
        ImageButton btnMinimize = floatingMenuView.findViewById(R.id.btn_minimize);
        TextView tvOverlayMode = floatingMenuView.findViewById(R.id.tv_overlay_mode);
        Button btnTestAdb = floatingMenuView.findViewById(R.id.btn_test_adb);
        Button btnDeviceInfo = floatingMenuView.findViewById(R.id.btn_device_info);
        Button btnCloseService = floatingMenuView.findViewById(R.id.btn_close_service);
        TextView tvLog = floatingMenuView.findViewById(R.id.tv_floating_log);

        if (tvOverlayMode != null) {
            if (ShizukuHelper.isPermissionGranted()) {
                tvOverlayMode.setText("Modo: Shizuku (ADB Rootless Activo)");
                tvOverlayMode.setTextColor(Color.parseColor("#4ADE80"));
            } else {
                tvOverlayMode.setText("Modo: No-Root (Estándar)");
                tvOverlayMode.setTextColor(Color.parseColor("#FACC15"));
            }
        }

        if (header != null) {
            header.setOnTouchListener(new View.OnTouchListener() {
                private int initialX, initialY;
                private float initialTouchX, initialTouchY;

                @Override
                public boolean onTouch(View v, MotionEvent event) {
                    switch (event.getAction()) {
                        case MotionEvent.ACTION_DOWN:
                            initialX = menuParams.x;
                            initialY = menuParams.y;
                            initialTouchX = event.getRawX();
                            initialTouchY = event.getRawY();
                            return true;
                        case MotionEvent.ACTION_MOVE:
                            menuParams.x = initialX + (int) (event.getRawX() - initialTouchX);
                            menuParams.y = initialY + (int) (event.getRawY() - initialTouchY);
                            try {
                                if (isMenuShowing && floatingMenuView.isAttachedToWindow()) {
                                    windowManager.updateViewLayout(floatingMenuView, menuParams);
                                }
                            } catch (Exception ignored) {}
                            return true;
                    }
                    return false;
                }
            });
        }

        if (btnMinimize != null) {
            btnMinimize.setOnClickListener(v -> showBubble());
        }

        if (btnTestAdb != null) {
            btnTestAdb.setOnClickListener(v -> {
                if (ShizukuHelper.isPermissionGranted()) {
                    if (tvLog != null) tvLog.setText("Ejecutando comando ADB vía Shizuku...");
                    new Thread(() -> {
                        String result = ShizukuHelper.executeAdbCommand("getprop ro.product.model");
                        mainHandler.post(() -> {
                            if (tvLog != null) tvLog.setText("ADB Respuesta: " + result);
                        });
                    }).start();
                } else {
                    if (tvLog != null) tvLog.setText("¡Shizuku no autorizado! Abre la app principal.");
                    Toast.makeText(this, "Permiso ADB de Shizuku requerido", Toast.LENGTH_SHORT).show();
                }
            });
        }

        if (btnDeviceInfo != null) {
            btnDeviceInfo.setOnClickListener(v -> {
                String info = "Dispositivo: " + Build.MANUFACTURER + " " + Build.MODEL + " (Android " + Build.VERSION.RELEASE + ", SDK " + Build.VERSION.SDK_INT + ")";
                if (tvLog != null) tvLog.setText(info);
            });
        }

        if (btnCloseService != null) {
            btnCloseService.setOnClickListener(v -> stopSelf());
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private void initBubbleListeners() {
        if (floatingBubbleView == null) return;

        floatingBubbleView.setOnTouchListener(new View.OnTouchListener() {
            private int initialX, initialY;
            private float initialTouchX, initialTouchY;
            private long touchStartTime;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        touchStartTime = System.currentTimeMillis();
                        initialX = bubbleParams.x;
                        initialY = bubbleParams.y;
                        initialTouchX = event.getRawX();
                        initialTouchY = event.getRawY();
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        bubbleParams.x = initialX + (int) (event.getRawX() - initialTouchX);
                        bubbleParams.y = initialY + (int) (event.getRawY() - initialTouchY);
                        try {
                            if (isBubbleShowing && floatingBubbleView.isAttachedToWindow()) {
                                windowManager.updateViewLayout(floatingBubbleView, bubbleParams);
                            }
                        } catch (Exception ignored) {}
                        return true;
                    case MotionEvent.ACTION_UP:
                        long duration = System.currentTimeMillis() - touchStartTime;
                        float diffX = Math.abs(event.getRawX() - initialTouchX);
                        float diffY = Math.abs(event.getRawY() - initialTouchY);
                        if (duration < 300 && diffX < 25 && diffY < 25) {
                            showMenu();
                        }
                        return true;
                }
                return false;
            }
        });
    }

    private void showBubble() {
        try {
            if (isMenuShowing && floatingMenuView != null && floatingMenuView.isAttachedToWindow()) {
                windowManager.removeView(floatingMenuView);
                isMenuShowing = false;
            }
            if (!isBubbleShowing && floatingBubbleView != null) {
                windowManager.addView(floatingBubbleView, bubbleParams);
                isBubbleShowing = true;
            }
        } catch (Exception e) {
            Log.e(TAG, "Error switching to bubble", e);
        }
    }

    private void showMenu() {
        try {
            if (isBubbleShowing && floatingBubbleView != null && floatingBubbleView.isAttachedToWindow()) {
                windowManager.removeView(floatingBubbleView);
                isBubbleShowing = false;
            }
            if (!isMenuShowing && floatingMenuView != null) {
                windowManager.addView(floatingMenuView, menuParams);
                isMenuShowing = true;
            }
        } catch (Exception e) {
            Log.e(TAG, "Error switching to menu", e);
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (!isMenuShowing && !isBubbleShowing) {
            setupFloatingViews();
        } else if (isBubbleShowing) {
            showMenu();
        }
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        try {
            if (floatingMenuView != null && floatingMenuView.isAttachedToWindow()) {
                windowManager.removeView(floatingMenuView);
            }
            if (floatingBubbleView != null && floatingBubbleView.isAttachedToWindow()) {
                windowManager.removeView(floatingBubbleView);
            }
        } catch (Exception ignored) {}
        isMenuShowing = false;
        isBubbleShowing = false;
    }
}
