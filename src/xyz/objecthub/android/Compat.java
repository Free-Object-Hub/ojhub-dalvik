package xyz.objecthub.android;

import android.app.ActionBar;
import android.app.Activity;
import android.content.Context;
import android.graphics.drawable.Drawable;
import android.os.StrictMode;
import android.widget.Button;
import android.widget.LinearLayout;

/**
 * Шов для вызовов выше API 9 (Android 2.3). Здесь настоящие реализации (API 19), в
 * LEGACYDROID=1 этот файл заменяет legacy/src/xyz/objecthub/android/Compat.java.
 * Новый вызов выше API 9 клади сюда, а не в страницы: тогда legacy-сборка
 * (android.jar API 10) остаётся компилируемой, а основная работает как раньше.
 */
public final class Compat {
	private Compat() {}

	/** Тема Activity. */
	public static int theme(boolean night) {
		return night
			? android.R.style.Theme_DeviceDefault
			: android.R.style.Theme_DeviceDefault_Light;
	}

	/** Адрес джейла: subtitle системного ActionBar. null - убрать. */
	public static void subtitle(Activity a, String s) {
		ActionBar bar = a.getActionBar();
		if (bar != null) bar.setSubtitle(s);
	}

	/** Системная кнопка нижнего ряда, без КАПСА. */
	public static Button barButton(Context c) {
		Button t = new Button(c, null, android.R.attr.buttonBarButtonStyle);
		t.setAllCaps(false);
		return t;
	}

	/** Разделитель между детьми LinearLayout. */
	public static void dividers(LinearLayout l, Drawable d) {
		l.setDividerDrawable(d);
		l.setShowDividers(LinearLayout.SHOW_DIVIDER_MIDDLE);
	}

	/** Закрыть всё приложение (все Activity задачи). */
	public static void closeAll(Activity a) {
		a.finishAffinity();
	}

	/** Debug-проверки утечек. Звать только в debuggable-сборке. */
	public static void strictVm() {
		StrictMode.setVmPolicy(new StrictMode.VmPolicy.Builder()
			.detectActivityLeaks().detectLeakedClosableObjects()
			.detectLeakedRegistrationObjects()
			.penaltyLog().build());
	}
}
