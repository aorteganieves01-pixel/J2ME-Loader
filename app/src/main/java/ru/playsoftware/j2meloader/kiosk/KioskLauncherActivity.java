package ru.playsoftware.j2meloader.kiosk;

import static ru.playsoftware.j2meloader.util.Constants.KEY_MIDLET_NAME;

import android.app.Activity;
import android.content.Intent;
import android.content.res.AssetManager;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import javax.microedition.shell.MicroActivity;

import ru.playsoftware.j2meloader.config.Config;
import ru.playsoftware.j2meloader.util.FileUtils;

/**
 * Unica actividad de entrada de la app. Copia (una sola vez) el juego incluido en assets
 * a la carpeta del emulador y abre MicroActivity directamente, sin pasar por la lista
 * de aplicaciones de J2ME Loader.
 */
public class KioskLauncherActivity extends Activity {
	private static final String TAG = "KioskLauncher";
	private static final String MARKER = ".kiosk_version";

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		try {
			File appDir = installGame();
			Intent intent = new Intent(Intent.ACTION_DEFAULT, Uri.parse(appDir.getAbsolutePath()),
					this, MicroActivity.class);
			intent.putExtra(KEY_MIDLET_NAME, KioskConfig.APP_NAME);
			intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
			startActivity(intent);
		} catch (Throwable t) {
			Log.e(TAG, "No se pudo preparar el juego", t);
			Toast.makeText(this, "Error: " + t, Toast.LENGTH_LONG).show();
		}
		finish();
	}

	private File installGame() throws IOException {
		File emulatorDir = new File(Config.getEmulatorDir());
		if (!FileUtils.initWorkDir(emulatorDir)) {
			throw new IOException("No se puede escribir en " + emulatorDir);
		}
		File appDir = new File(Config.getAppDir(), KioskConfig.APP_DIR_NAME);
		File cfgDir = new File(Config.getConfigsDir(), KioskConfig.APP_DIR_NAME);
		File marker = new File(appDir, MARKER);
		String version = String.valueOf(KioskConfig.ASSET_VERSION);
		if (marker.exists() && version.equals(readText(marker))
				&& new File(appDir, "converted.dex").exists()
				&& new File(cfgDir, "config.json").exists()) {
			return appDir;
		}
		unzipAsset(getAssets(), KioskConfig.ASSET_ZIP, appDir, cfgDir);
		writeText(marker, version);
		return appDir;
	}

	/** Descomprime assets/kiosk/BounceTales.zip: converted/* -> appDir, config/* -> cfgDir. */
	private static void unzipAsset(AssetManager assets, String assetName, File appDir, File cfgDir)
			throws IOException {
		if (!appDir.isDirectory() && !appDir.mkdirs()) {
			throw new IOException("No se puede crear " + appDir);
		}
		if (!cfgDir.isDirectory() && !cfgDir.mkdirs()) {
			throw new IOException("No se puede crear " + cfgDir);
		}
		int count = 0;
		try (ZipInputStream zin = new ZipInputStream(assets.open(assetName))) {
			ZipEntry entry;
			byte[] buf = new byte[16 * 1024];
			while ((entry = zin.getNextEntry()) != null) {
				if (entry.isDirectory()) {
					continue;
				}
				String name = entry.getName();
				File dstDir;
				if (name.startsWith("converted/")) {
					dstDir = appDir;
				} else if (name.startsWith("config/")) {
					dstDir = cfgDir;
				} else {
					continue;
				}
				String fileName = name.substring(name.indexOf('/') + 1);
				if (fileName.isEmpty() || fileName.contains("/") || fileName.contains("..")) {
					continue;
				}
				try (OutputStream out = new FileOutputStream(new File(dstDir, fileName))) {
					int n;
					while ((n = zin.read(buf)) > 0) {
						out.write(buf, 0, n);
					}
				}
				count++;
			}
		}
		if (count == 0) {
			throw new IOException("assets/" + assetName + " esta vacio o no existe");
		}
	}

	private static String readText(File f) {
		try (InputStream in = new java.io.FileInputStream(f)) {
			byte[] b = new byte[(int) Math.min(f.length(), 64)];
			int n = in.read(b);
			return new String(b, 0, Math.max(n, 0)).trim();
		} catch (IOException e) {
			return "";
		}
	}

	private static void writeText(File f, String text) throws IOException {
		try (FileOutputStream out = new FileOutputStream(f)) {
			out.write(text.getBytes());
		}
	}
}
