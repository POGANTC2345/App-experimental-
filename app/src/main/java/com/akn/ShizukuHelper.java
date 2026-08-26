package com.akn;

import android.content.Context;
import android.content.pm.PackageManager;
import android.util.Log;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.lang.reflect.Method;

import rikka.shizuku.Shizuku;
import rikka.shizuku.ShizukuProvider;

public class ShizukuHelper {
    private static final String TAG = "ShizukuHelper";
    public static final int SHIZUKU_REQ_CODE = 9001;

    public static boolean isShizukuInstalled(Context context) {
        try {
            context.getPackageManager().getPackageInfo(ShizukuProvider.MANAGER_APPLICATION_ID, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    public static boolean isShizukuRunning() {
        try {
            return Shizuku.pingBinder();
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean isPermissionGranted() {
        if (!isShizukuRunning()) {
            return false;
        }
        try {
            if (Shizuku.isPreV11()) {
                return false;
            }
            return Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED;
        } catch (Throwable t) {
            return false;
        }
    }

    public static void requestPermission() {
        if (isShizukuRunning()) {
            try {
                if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                    Shizuku.requestPermission(SHIZUKU_REQ_CODE);
                }
            } catch (Throwable t) {
                Log.e(TAG, "Failed to request Shizuku permission", t);
            }
        }
    }

    public static String executeAdbCommand(String command) {
        if (!isPermissionGranted()) {
            return "Error: Shizuku no tiene permisos.";
        }
        StringBuilder output = new StringBuilder();
        try {
            Process process = null;
            try {
                Method newProcessMethod = Shizuku.class.getMethod("newProcess", String[].class, String[].class, String.class);
                newProcessMethod.setAccessible(true);
                process = (Process) newProcessMethod.invoke(null, new String[]{"sh", "-c", command}, null, null);
            } catch (NoSuchMethodException e) {
                Method newProcessMethod = Shizuku.class.getDeclaredMethod("newProcess", String[].class, String[].class, String.class);
                newProcessMethod.setAccessible(true);
                process = (Process) newProcessMethod.invoke(null, new String[]{"sh", "-c", command}, null, null);
            }

            if (process != null) {
                BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
                String line;
                while ((line = reader.readLine()) != null) {
                    output.append(line).append("\n");
                }
                reader.close();
                process.waitFor();
            }

            if (output.length() == 0) {
                output.append("Comando ejecutado con éxito.");
            }
        } catch (Throwable t) {
            Log.e(TAG, "Error executing Shizuku command: " + command, t);
            return "Fallo en ejecución: " + t.getMessage();
        }
        return output.toString().trim();
    }
}
