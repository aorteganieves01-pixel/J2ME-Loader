package ru.playsoftware.j2meloader.kiosk;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.SparseIntArray;
import android.view.MotionEvent;
import android.view.View;

import javax.microedition.lcdui.Displayable;
import javax.microedition.shell.MicroActivity;
import javax.microedition.util.ContextHolder;

/**
 * Controles en pantalla del modo quiosco:
 *  - joystick (abajo a la izquierda): izquierda / derecha / arriba / abajo, con diagonales
 *  - boton A (abajo a la derecha): tecla central (OK / accion)
 *  - boton pausa y boton menu (arriba a la derecha)
 *
 * Solo consume los toques que caen sobre un control; el resto pasa al juego.
 */
public class GameControlsView extends View {
	// ---- Ajustes faciles de cambiar ----
	// El boton "menu" abre un menu propio (Continuar / Salir): este juego no usa softkeys en los niveles.
	/**
	 * false: el boton pausa envia la softkey derecha (-7), que es la tecla con la que Bounce Tales
	 * abre su menu de pausa durante el nivel. true: pausa el MIDlet (pauseApp) en su lugar.
	 */
	private static final boolean PAUSE_USES_MIDLET_PAUSE = false;
	private static final int PAUSE_KEY = javax.microedition.lcdui.Canvas.KEY_SOFT_RIGHT;
	/** Opacidad de los controles (0-255). */
	private static final int ALPHA = 110;

	private static final int ACTION_NONE = 0;
	private static final int ACTION_JOYSTICK = 1;
	private static final int ACTION_FIRE = 2;
	private static final int ACTION_PAUSE = 3;
	private static final int ACTION_MENU = 4;
	private static final int ACTION_STAR = 5;

	private static final int DIR_LEFT = 1;
	private static final int DIR_RIGHT = 2;
	private static final int DIR_UP = 4;
	private static final int DIR_DOWN = 8;

	private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final float density;

	// geometria del joystick
	private float joyCx, joyCy, joyRadius;
	private float thumbX, thumbY;
	// botones circulares
	private final float[] fireC = new float[3];  // x, y, r
	private final float[] pauseC = new float[3];
	private final float[] menuC = new float[3];
	private final float[] starC = new float[3];  // boton * (cambio de forma)

	/** pointerId -> accion */
	private final SparseIntArray pointers = new SparseIntArray();
	private int joyPointerId = -1;
	private int heldDirs = 0;
	private boolean firePressed, pausePressed, menuPressed, starPressed;

	public GameControlsView(Context context) {
		super(context);
		density = context.getResources().getDisplayMetrics().density;
		stroke.setStyle(Paint.Style.STROKE);
		stroke.setStrokeWidth(2 * density);
		text.setTextAlign(Paint.Align.CENTER);
		text.setFakeBoldText(true);
		setClickable(false);
		setFocusable(false);
	}

	@Override
	protected void onSizeChanged(int w, int h, int oldw, int oldh) {
		float margin = 36 * density;
		joyRadius = Math.min(70 * density, Math.min(w, h) * 0.22f);
		joyCx = margin + joyRadius;
		joyCy = h - margin - joyRadius;
		thumbX = joyCx;
		thumbY = joyCy;

		float r = Math.min(40 * density, Math.min(w, h) * 0.12f);
		fireC[0] = w - margin - r;
		fireC[1] = h - margin - r;
		fireC[2] = r;

		float sr = r * 0.8f;
		starC[0] = fireC[0] - r - sr - 18 * density;
		starC[1] = fireC[1] + r - sr;
		starC[2] = sr;

		float small = r * 0.62f;
		menuC[0] = w - margin - small;
		menuC[1] = margin + small;
		menuC[2] = small;
		pauseC[0] = menuC[0] - small * 2 - 14 * density;
		pauseC[1] = menuC[1];
		pauseC[2] = small;
	}

	@Override
	protected void onDraw(Canvas c) {
		// joystick
		drawCircle(c, joyCx, joyCy, joyRadius, false);
		drawCircle(c, thumbX, thumbY, joyRadius * 0.42f, heldDirs != 0);
		// A
		drawCircle(c, fireC[0], fireC[1], fireC[2], firePressed);
		drawLabel(c, "A", fireC[0], fireC[1], fireC[2] * 0.9f);
		// * (cambio de forma)
		drawCircle(c, starC[0], starC[1], starC[2], starPressed);
		drawAsterisk(c);
		// pausa
		drawCircle(c, pauseC[0], pauseC[1], pauseC[2], pausePressed);
		drawPauseIcon(c);
		// menu
		drawCircle(c, menuC[0], menuC[1], menuC[2], menuPressed);
		drawMenuIcon(c);
	}

	private void drawCircle(Canvas c, float x, float y, float r, boolean pressed) {
		fill.setColor(pressed ? 0xFFFFFFFF : 0xFFB0B0B0);
		fill.setAlpha(pressed ? ALPHA + 60 : ALPHA);
		c.drawCircle(x, y, r, fill);
		stroke.setColor(0xFFFFFFFF);
		stroke.setAlpha(ALPHA + 40);
		c.drawCircle(x, y, r, stroke);
	}

	private void drawLabel(Canvas c, String s, float x, float y, float size) {
		text.setColor(0xFFFFFFFF);
		text.setAlpha(ALPHA + 100);
		text.setTextSize(size);
		c.drawText(s, x, y + size * 0.35f, text);
	}

	private void drawAsterisk(Canvas c) {
		fill.setStyle(Paint.Style.STROKE);
		fill.setStrokeWidth(3 * density);
		fill.setStrokeCap(Paint.Cap.ROUND);
		fill.setColor(0xFFFFFFFF);
		fill.setAlpha(ALPHA + 100);
		float len = starC[2] * 0.5f;
		for (int i = 0; i < 3; i++) {
			double ang = Math.toRadians(90 + 60 * i);
			float dx = (float) (Math.cos(ang) * len);
			float dy = (float) (Math.sin(ang) * len);
			c.drawLine(starC[0] - dx, starC[1] - dy, starC[0] + dx, starC[1] + dy, fill);
		}
		fill.setStyle(Paint.Style.FILL);
		fill.setStrokeWidth(0);
	}

	private void drawPauseIcon(Canvas c) {
		fill.setColor(0xFFFFFFFF);
		fill.setAlpha(ALPHA + 100);
		float r = pauseC[2];
		float w = r * 0.28f, h = r * 0.8f, gap = r * 0.22f;
		RectF a = new RectF(pauseC[0] - gap - w, pauseC[1] - h / 2, pauseC[0] - gap, pauseC[1] + h / 2);
		RectF b = new RectF(pauseC[0] + gap, pauseC[1] - h / 2, pauseC[0] + gap + w, pauseC[1] + h / 2);
		c.drawRect(a, fill);
		c.drawRect(b, fill);
	}

	private void drawMenuIcon(Canvas c) {
		fill.setColor(0xFFFFFFFF);
		fill.setAlpha(ALPHA + 100);
		float r = menuC[2];
		float w = r * 1.0f, h = r * 0.16f, step = r * 0.32f;
		for (int i = -1; i <= 1; i++) {
			RectF bar = new RectF(menuC[0] - w / 2, menuC[1] + i * step - h / 2,
					menuC[0] + w / 2, menuC[1] + i * step + h / 2);
			c.drawRect(bar, fill);
		}
	}

	// ------------------------------------------------------------------ toques

	private boolean inCircle(float[] c, float x, float y, float extra) {
		float dx = x - c[0], dy = y - c[1];
		float r = c[2] + extra;
		return dx * dx + dy * dy <= r * r;
	}

	private int hitTest(float x, float y) {
		float pad = 10 * density;
		if (inCircle(menuC, x, y, pad)) return ACTION_MENU;
		if (inCircle(pauseC, x, y, pad)) return ACTION_PAUSE;
		if (inCircle(starC, x, y, pad)) return ACTION_STAR;
		if (inCircle(fireC, x, y, pad)) return ACTION_FIRE;
		float dx = x - joyCx, dy = y - joyCy;
		float r = joyRadius * 1.35f; // zona de agarre un poco mayor que el dibujo
		if (dx * dx + dy * dy <= r * r) return ACTION_JOYSTICK;
		return ACTION_NONE;
	}

	@Override
	public boolean onTouchEvent(MotionEvent e) {
		int masked = e.getActionMasked();
		switch (masked) {
			case MotionEvent.ACTION_DOWN:
			case MotionEvent.ACTION_POINTER_DOWN: {
				int idx = e.getActionIndex();
				int id = e.getPointerId(idx);
				int action = hitTest(e.getX(idx), e.getY(idx));
				if (action == ACTION_NONE) {
					return pointers.size() > 0; // no es nuestro: que lo atienda el juego
				}
				pointers.put(id, action);
				onControlDown(action, id, e.getX(idx), e.getY(idx));
				return true;
			}
			case MotionEvent.ACTION_MOVE: {
				for (int i = 0; i < e.getPointerCount(); i++) {
					int id = e.getPointerId(i);
					if (id == joyPointerId) {
						updateJoystick(e.getX(i), e.getY(i));
					}
				}
				return pointers.size() > 0;
			}
			case MotionEvent.ACTION_UP:
			case MotionEvent.ACTION_POINTER_UP: {
				int idx = e.getActionIndex();
				int id = e.getPointerId(idx);
				int action = pointers.get(id, ACTION_NONE);
				if (action != ACTION_NONE) {
					pointers.delete(id);
					onControlUp(action);
				}
				return action != ACTION_NONE || pointers.size() > 0;
			}
			case MotionEvent.ACTION_CANCEL: {
				releaseAll();
				return true;
			}
			default:
				return pointers.size() > 0;
		}
	}

	private void onControlDown(int action, int pointerId, float x, float y) {
		switch (action) {
			case ACTION_JOYSTICK:
				joyPointerId = pointerId;
				updateJoystick(x, y);
				break;
			case ACTION_FIRE:
				firePressed = true;
				sendKey(javax.microedition.lcdui.Canvas.KEY_FIRE, true);
				break;
			case ACTION_STAR:
				starPressed = true;
				sendKey(javax.microedition.lcdui.Canvas.KEY_STAR, true);
				break;
			case ACTION_PAUSE:
				pausePressed = true;
				if (PAUSE_USES_MIDLET_PAUSE) {
					MicroActivity a = ContextHolder.getActivity();
					if (a != null) {
						a.setKioskPaused(!a.isKioskPaused());
					}
				} else {
					sendKey(PAUSE_KEY, true);
				}
				break;
			case ACTION_MENU: {
				MicroActivity a = ContextHolder.getActivity();
				if (a != null) {
					a.showKioskMenu();
				}
				break;
			}
			default:
				break;
		}
		invalidate();
	}

	private void onControlUp(int action) {
		switch (action) {
			case ACTION_JOYSTICK:
				joyPointerId = -1;
				thumbX = joyCx;
				thumbY = joyCy;
				setDirs(0);
				break;
			case ACTION_FIRE:
				firePressed = false;
				sendKey(javax.microedition.lcdui.Canvas.KEY_FIRE, false);
				break;
			case ACTION_STAR:
				starPressed = false;
				sendKey(javax.microedition.lcdui.Canvas.KEY_STAR, false);
				break;
			case ACTION_PAUSE:
				pausePressed = false;
				if (!PAUSE_USES_MIDLET_PAUSE) {
					sendKey(PAUSE_KEY, false);
				}
				break;
			case ACTION_MENU:
				break;
			default:
				break;
		}
		invalidate();
	}

	private void releaseAll() {
		pointers.clear();
		joyPointerId = -1;
		thumbX = joyCx;
		thumbY = joyCy;
		setDirs(0);
		if (firePressed) sendKey(javax.microedition.lcdui.Canvas.KEY_FIRE, false);
		if (pausePressed && !PAUSE_USES_MIDLET_PAUSE) sendKey(PAUSE_KEY, false);
		if (starPressed) sendKey(javax.microedition.lcdui.Canvas.KEY_STAR, false);
		firePressed = pausePressed = menuPressed = starPressed = false;
		invalidate();
	}

	private void updateJoystick(float x, float y) {
		float dx = x - joyCx, dy = y - joyCy;
		float dist = (float) Math.hypot(dx, dy);
		float max = joyRadius;
		if (dist > max) {
			dx = dx / dist * max;
			dy = dy / dist * max;
			dist = max;
		}
		thumbX = joyCx + dx;
		thumbY = joyCy + dy;

		int dirs = 0;
		float dead = joyRadius * 0.28f;
		if (dist > dead) {
			// zonas de 45 grados: si el eje secundario pasa del ~38% del principal, hay diagonal
			float ax = Math.abs(dx), ay = Math.abs(dy);
			if (ax > ay * 0.38f) dirs |= dx < 0 ? DIR_LEFT : DIR_RIGHT;
			if (ay > ax * 0.38f) dirs |= dy < 0 ? DIR_UP : DIR_DOWN;
		}
		setDirs(dirs);
		invalidate();
	}

	private void setDirs(int dirs) {
		if (dirs == heldDirs) return;
		int changed = dirs ^ heldDirs;
		int old = heldDirs;
		heldDirs = dirs;
		// primero se sueltan las que ya no estan, luego se presionan las nuevas
		for (int bit : new int[]{DIR_LEFT, DIR_RIGHT, DIR_UP, DIR_DOWN}) {
			if ((changed & bit) != 0 && (old & bit) != 0) sendKey(keyFor(bit), false);
		}
		for (int bit : new int[]{DIR_LEFT, DIR_RIGHT, DIR_UP, DIR_DOWN}) {
			if ((changed & bit) != 0 && (dirs & bit) != 0) sendKey(keyFor(bit), true);
		}
	}

	private static int keyFor(int dir) {
		switch (dir) {
			case DIR_LEFT:
				return javax.microedition.lcdui.Canvas.KEY_LEFT;
			case DIR_RIGHT:
				return javax.microedition.lcdui.Canvas.KEY_RIGHT;
			case DIR_UP:
				return javax.microedition.lcdui.Canvas.KEY_UP;
			default:
				return javax.microedition.lcdui.Canvas.KEY_DOWN;
		}
	}

	private void sendKey(int keyCode, boolean down) {
		MicroActivity activity = ContextHolder.getActivity();
		if (activity == null) return;
		Displayable current = activity.getCurrent();
		if (!(current instanceof javax.microedition.lcdui.Canvas)) return;
		javax.microedition.lcdui.Canvas canvas = (javax.microedition.lcdui.Canvas) current;
		if (down) {
			canvas.postKeyPressed(keyCode);
		} else {
			canvas.postKeyReleased(keyCode);
		}
	}
}
