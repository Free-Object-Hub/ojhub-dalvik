package xyz.objecthub.android;

import android.content.Context;
import android.os.Build;
import android.util.DisplayMetrics;
import android.view.Display;
import android.view.WindowManager;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.security.MessageDigest;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Порт класса Fingerprint из веб-клиента, адаптированный под Android.
 * Отдаёт пару (device-static, deviceDynamic) для привязки устройства:
 *   staticName  - SHA-256 от постоянных параметров, стабилен на устройстве
 *   dynamic     - URL-encoded JSON от переменных (UA, экран, таймзона, время)
 *
 * Два поля идут в: POST логина (&device=&deviceDynamic=) и заголовок
 * device-static (на все запросы нашего сервера через Http.defaultHeaders).
 *
 * В отличие от веба, "canvas" и "webgl" тут заменены на Build.FINGERPRINT,
 * Build.HARDWARE и т.п. - серверу важна стабильность хеша, а не совпадение
 * с браузерным.
 */
public final class Fingerprint {
	/** Последний сгенерированный статический хеш, чтобы не считать SHA дважды. */
	public static volatile String staticName;

	private Fingerprint() {}

	/**
	 * Сгенерировать и запомнить отпечаток. Только UI-поток (нужен context
	 * для DisplayMetrics; в фоне тоже работает, но context должен быть жив).
	 * Возвращает объект {device, deviceDynamic} как в вебе, чтобы логин мог
	 * положить его в urlDone.
	 */
	public static JSONObject generate(Context ctx) {
		JSONObject out = new JSONObject();
		try {
			if (staticName == null) staticName = permanent(ctx);
			out.put("device", staticName);
			out.put("deviceDynamic", dynamic(ctx));
		} catch (JSONException e) {
			// не JSON, но мы сами кладём - сюда не попадём
		}
		Http.defaultHeaders.put("device-static", staticName);
		return out;
	}

	/** Сброс: следующая привязка заново посчитает хеш. */
	public static void reset() {
		staticName = null;
		synchronized (Http.defaultHeaders) {
			Http.defaultHeaders.remove("device-static");
		}
	}

	private static String permanent(Context ctx) {
		JSONObject c = new JSONObject();
		try {
			DisplayMetrics dm = metrics(ctx);

			c.put("colorDepth", pixelFormatBits(ctx));
			c.put("pixelRatio", (int) (dm.density * 100));      // int, чтобы не ловить float-шум
			c.put("hardwareConcurrency", Runtime.getRuntime().availableProcessors());
			c.put("deviceMemoryMB", Runtime.getRuntime().maxMemory() / (1024 * 1024));
			// аналоги canvas/webgl: то, что уникально для прошивки/железа
			c.put("fingerprint", Build.FINGERPRINT);             // уникален для сборки
			c.put("hardware", Build.HARDWARE);
			c.put("board", Build.BOARD);
			c.put("device", Build.DEVICE);
			c.put("brand", Build.BRAND);
			c.put("product", Build.PRODUCT);
			c.put("manufacturer", Build.MANUFACTURER);
			c.put("model", Build.MODEL);
			c.put("abi", Build.CPU_ABI);
			c.put("abi2", Build.CPU_ABI2);
			c.put("sdk", Build.VERSION.SDK_INT);
			c.put("release", Build.VERSION.RELEASE);
			// "fonts": в вебе список установленных шрифтов. На Android
			// перечисление шрифтов дорого и бесполезно - сервер их не сверяет.
		} catch (JSONException e) {
			// см. generate: сюда не попадём
		}
		return sha256(c.toString());
	}

	private static String dynamic(Context ctx) {
		DisplayMetrics dm = metrics(ctx);
		JSONObject o = new JSONObject();
		try {
			o.put("userAgent", ua());
			o.put("viewport", dm.widthPixels + "x" + dm.heightPixels);
			o.put("timezone", TimeZone.getDefault().getID());
			o.put("languages", Locale.getDefault().toString());
			o.put("timestamp", System.currentTimeMillis());
		} catch (JSONException e) {
			// см. generate
		}
		return encode(o.toString());
	}

	private static DisplayMetrics metrics(Context ctx) {
		DisplayMetrics dm = new DisplayMetrics();
		WindowManager wm = (WindowManager) ctx.getSystemService(Context.WINDOW_SERVICE);
		if (wm != null) {
			Display d = wm.getDefaultDisplay();
			d.getMetrics(dm); // доступно с API 17, у нас minSdk 19 - ок
		}
		return dm;
	}

	private static int pixelFormatBits(Context ctx) {
		WindowManager wm = (WindowManager) ctx.getSystemService(Context.WINDOW_SERVICE);
		if (wm == null) return 0;
		return wm.getDefaultDisplay().getPixelFormat();
	}

	private static String ua() {
		return "OjHubDalvik/" + BuildInfo.REV
				+ " (" + Build.MANUFACTURER + " " + Build.MODEL + "; "
				+ Build.VERSION.RELEASE + " sdk" + Build.VERSION.SDK_INT + "; "
				+ Build.CPU_ABI + ")";
	}

	/** URL-encode как encodeURIComponent: пробел -> %20, а не +. */
	private static String encode(String s) {
		try {
			return java.net.URLEncoder.encode(s, "UTF-8").replace("+", "%20");
		} catch (Exception e) {
			return "";
		}
	}

	private static String sha256(String s) {
		try {
			MessageDigest md = MessageDigest.getInstance("SHA-256");
			byte[] d = md.digest(s.getBytes("UTF-8"));
			StringBuilder sb = new StringBuilder(d.length * 2);
			for (int i = 0; i < d.length; i++) {
				int b = d[i] & 0xff;
				if (b < 16) sb.append('0');
				sb.append(Integer.toHexString(b));
			}
			return sb.toString();
		} catch (Exception e) {
			return "";
		}
	}
}
