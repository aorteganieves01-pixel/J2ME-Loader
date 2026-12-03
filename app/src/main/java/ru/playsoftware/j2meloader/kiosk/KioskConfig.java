package ru.playsoftware.j2meloader.kiosk;

import ru.playsoftware.j2meloader.config.ProfileModel;

/**
 * Modo "quiosco": la app arranca directo en un solo juego (Bounce Tales),
 * siempre en horizontal, a pantalla completa y con escalado bilineal.
 * Para volver al J2ME Loader normal basta con poner ENABLED = false.
 */
public final class KioskConfig {
	private KioskConfig() {
	}

	public static final boolean ENABLED = true;

	/** Nombre mostrado del juego. */
	public static final String APP_NAME = "Bounce Tales";
	/** Carpeta del juego dentro de <emulador>/converted y <emulador>/configs (sin espacios). */
	public static final String APP_DIR_NAME = "BounceTales";
	/** Zip dentro de assets/ con el juego ya convertido (carpetas converted/ y config/). */
	public static final String ASSET_ZIP = "kiosk/BounceTales.zip";
	/** Sube este número si cambias los archivos de assets/kiosk para forzar su recopia. */
	public static final int ASSET_VERSION = 1;

	/** Resolucion virtual del juego (se estira a toda la pantalla). */
	public static final int SCREEN_WIDTH = 640;
	public static final int SCREEN_HEIGHT = 360;

	/** Orientacion 3 = horizontal (ver MicroActivity.ORIENTATION_LANDSCAPE). */
	private static final int ORIENTATION_LANDSCAPE = 3;
	/** Tipo de escala 2 = llenar toda la ventana ignorando la relacion de aspecto. */
	private static final int SCALE_FILL = 2;
	/** Modo de graficos 1 = OpenGL ES; ahi el filtro es GL_LINEAR (bilineal). */
	private static final int GRAPHICS_GL = 1;

	/** Fuerza los ajustes del modo quiosco aunque el config.json diga otra cosa. */
	public static void enforce(ProfileModel p) {
		if (!ENABLED || p == null) {
			return;
		}
		p.orientation = ORIENTATION_LANDSCAPE;
		p.screenWidth = SCREEN_WIDTH;
		p.screenHeight = SCREEN_HEIGHT;
		p.screenScaleType = SCALE_FILL;
		p.screenScaleRatio = 100;
		p.screenGravity = 2;
		p.screenFilter = true;
		p.graphicsMode = GRAPHICS_GL;
		p.shader = null;
		p.forceFullscreen = true;
		p.showKeyboard = false; // el teclado virtual de J2ME Loader se reemplaza por GameControlsView
	}
}
