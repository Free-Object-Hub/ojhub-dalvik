package xyz.objecthub.android;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Переводы. Порт newHelper lang: плоский JSON ключ→строка,
 * при отсутствии ключа tr() возвращает сам ключ (как web).
 * Пакет качается с сервера, сырой текст кладётся в Prefs.
 */
public final class Lang {
	/** Версия web-клиента, из которой берётся набор ключей (helperStrVer). Меняется руками. */
	static final String WEB_CLI_VER = "0.99";
	/** Аналог currentLangVer в вебе: поднял число, у всех перекачается пакет. */
	static final int LANG_VER = 17;
	/** Ключ в Prefs для сырого текста пакета. */
	static final String PREF_PACKET = "LangPacket";

	/** Один словарь на процесс: страницы читают его через tr(). UI-поток. */
	private static final Map<String, String> table = new HashMap<String, String>();

	private Lang() {}

	/** Строка по ключу, либо сам ключ, если перевода нет. */
	public static String tr(String key) {
		String v = table.get(key);
		return v == null ? key : v;
	}

	static String url(String name) {
		return Api.ORIGIN + "/cli/" + WEB_CLI_VER + "/langs/" + name + ".json";
	}

	/** Поднять пакет из Prefs при старте. Без сети. */
	public static void restore() {
		String raw = Prefs.get(PREF_PACKET);
		if (raw != null) parse(raw);
	}

	/**
	 * Скачать пакет языка name (RU, EN, UA, DE, ES, EL, CHN).
	 * done вызывается в UI-потоке: true — пакет принят, false — сеть или формат.
	 * При ошибке старая таблица остаётся.
	 */
	public static void load(final String name, final Done done) {
		Http.go("GET", url(name), null, new Http.Done() {
			@Override
			public void done(String data) {
				boolean ok = false;
				if (data != null && data.startsWith("{")) {
					String raw = substitute(data);
					if (parse(raw)) {
						Prefs.set(PREF_PACKET, raw);
						ok = true;
					}
				}
				if (done != null) done.done(ok);
			}
		});
	}

	/** Callback без лямбд (API 19). */
	public interface Done {
		void done(boolean ok);
	}

	/** Подстановки +var+ в сыром тексте, до разбора JSON, как в newHelper. */
	private static String substitute(String raw) {
		raw = raw.replace("+helperStrVer+", "EARLY ALPHA");
		raw = raw.replace("+helperBuildNum+", "1");
		raw = raw.replace("+helperUrl+", Api.ORIGIN + "/");
		return raw;
	}

	/** Разбор плоского JSON. Возвращает false, если текст не разобрался. */
	private static boolean parse(String raw) {
		try {
			JSONObject o = new JSONObject(raw);
			Map<String, String> next = new HashMap<String, String>();
			Iterator<?> keys = o.keys();
			while (keys.hasNext()) {
				String k = (String) keys.next();
				next.put(k, o.optString(k, k));
			}
			table.clear();
			table.putAll(next);
			return true;
		} catch (Exception e) {
			return false;
		}
	}
}
