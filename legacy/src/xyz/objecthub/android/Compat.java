package xyz.objecthub.android;

import android.app.Activity;
import android.content.Context;
import android.graphics.drawable.Drawable;
import android.widget.Button;
import android.widget.LinearLayout;

/**
 * LEGACYDROID=1: замена основного Compat.java, только API 9. Сигнатуры те же.
 * Добавил метод в основной Compat - добавь его и сюда.
 */
public final class Compat {
	private Compat() {}

	public static int theme(boolean night) {
		return night ? android.R.style.Theme : android.R.style.Theme_Light;
	}

	/** На 2.3 ActionBar нет: адрес идёт в заголовок окна, без адреса там имя приложения. */
	public static void subtitle(Activity a, String s) {
		a.setTitle(s != null ? s : a.getApplicationInfo().loadLabel(a.getPackageManager()));
	}

	public static Button barButton(Context c) {
		return new Button(c);
	}

	/** Разделителя между детьми на API 9 нет (косметика). */
	public static void dividers(LinearLayout l, Drawable d) {}

	public static void closeAll(Activity a) {
		a.finish();
	}

	/** Эти проверки StrictMode появились в API 11-16. */
	public static void strictVm() {}
}
