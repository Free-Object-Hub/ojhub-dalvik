package xyz.objecthub.android;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;

import org.json.JSONException;
import org.json.JSONArray;
import org.json.JSONObject;

public final class LikesState {

    public static final HashMap<String, HashSet<Integer>> data =
            new HashMap<>();

    public static final HashMap<String, Integer> polls =
            new HashMap<>();

    public static final HashMap<Integer, String> chIdToStr =
            new HashMap<>();

    static {
        data.put("p", new HashSet<Integer>());
        data.put("c", new HashSet<Integer>());
        data.put("n", new HashSet<Integer>());
        data.put("g", new HashSet<Integer>());
        data.put("w", new HashSet<Integer>());
        data.put("f", new HashSet<Integer>());
        data.put("v", new HashSet<Integer>());

        String[] channels = {
            "p", "c", "n", "c", "c", "c",
            "n", "g", "w", "f", "c", "v", "c"
        };

        for (int i = 0; i < channels.length; i++)
            chIdToStr.put(i, channels[i]);
    }

    public static String transform(int ch) {
        if (ch == -3) return "f";
        if (ch == -2) return "g";
        if (ch == -1) return "w";
        if (ch >= 0) return "p";
        return String.valueOf(ch);
    }

    public static int get(String ch, int preId) {
        HashSet<Integer> set = data.get(ch);
        if (set == null) return 0;

        int id = Math.abs(preId);

        if (set.contains(id)) return 1;
        if (set.contains(-id)) return -1;

        return 0;
    }

    public static int get(int ch, int preId) {
        return get(transform(ch), preId);
    }

    public static void likeAdd(String ch, int preId) {
        HashSet<Integer> set = data.get(ch);
        if (set == null) return;

        int id = Math.abs(preId);
        set.remove(id);
        set.add(-id);
    }

    public static void dislAdd(String ch, int preId) {
        HashSet<Integer> set = data.get(ch);
        if (set == null) return;

        int id = Math.abs(preId);
        set.remove(-id);
        set.add(id);
    }

    public static void remove(String ch, int preId) {
        HashSet<Integer> set = data.get(ch);
        if (set == null) return;

        int id = Math.abs(preId);
        set.remove(id);
        set.remove(-id);
    }

    public static void push(String channel, JSONArray ids) {
        HashSet<Integer> set = data.get(channel);
        if (set == null) return;

        set.clear();

        if (ids == null) return;

        for (int i = 0; i < ids.length(); i++)
            set.add(ids.optInt(i));
    }

    public static int pollMine(int id) {
        Integer mask = polls.get("n" + id);
        return mask == null ? 0 : mask;
    }

    public static void pollSetMine(int id, int mask) {
        String key = "n" + id;

        if (mask != 0)
            polls.put(key, mask);
        else
            polls.remove(key);
    }

    public static void load(JSONObject parsed) {
        if (parsed == null) return;

        Iterator<String> keys = parsed.keys();

        while (keys.hasNext()) {
            String key = keys.next();

            if (key.equals("polls")) {
                JSONObject p = parsed.optJSONObject(key);
                if (p != null) {
                    Iterator<String> pollKeys = p.keys();
                    while (pollKeys.hasNext()) {
                        String pollKey = pollKeys.next();
                        polls.put(pollKey, p.optInt(pollKey));
                    }
                }
                continue;
            }

            JSONArray ids = parsed.optJSONArray(key);
            if (ids != null)
                push(key, ids);
        }
    }
	/**
	 * Перечитать с сервера мои лайки и маски голосов. Порт LIKES.init.
	 * Тихо: сеть/формат не те - молчим, страница как была.
	 * Кеш Http дедуплицирует вызовы: onActivityCreate зовёт на каждый поворот,
	 * но реально в сеть идёт раз в CACHE_MS или после dropCache (setToken).
	 */
	public static void init() {
		if (AppState.token == null || AppState.token.length() == 0) return;
		Http.cached(AppState.sData[2] + "likesT" + AppState.php, new Http.Done() {
			@Override
			public void done(String data) {
				if (data == null) return;
				if (data.length() == 0 || data.charAt(0) != '{') return;
				// как LIKES.polls = parsedData.polls || {}: заменяем, не мержим
				// (иначе после смены юзера остались бы чужие маски)
				polls.clear();
				try {
					load(new JSONObject(data));
				} catch (JSONException e) {
					// не JSON - сервер вернул числовой код ошибки
				}
			}
		});
	}

	/**
	 * Переключить лайк/дизлайк на объекте. Порт LIKES.checker.
	 * ch - номер канала как в chIdToStr (2 = новости, 0 = проекты...).
	 * type: -1 или 0 = лайк, 1 = дизлайк. Уже стоит любой - снимаем.
	 * Сеть зовёт сам вызывающий; здесь только in-memory состояние.
	 */
	public static void checker(int ch, int preId, int type) {
		String channel = chIdToStr.get(Integer.valueOf(ch));
		if (channel == null) return;
		HashSet<Integer> set = data.get(channel);
		if (set == null) return;
		int id = Math.abs(preId);
		if (set.contains(id) || set.contains(-id)) {
			remove(channel, id);
			return;
		}
		if (type == 1) dislAdd(channel, id);
		else likeAdd(channel, id);
	}}
