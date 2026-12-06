package xyz.objecthub.android;

import android.content.res.ColorStateList;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;

import org.json.JSONArray;
import org.json.JSONException;

public final class Likes {
	private Likes() {}

	/**
	 * Лайк/дизлайк. sendType - type для send/like (новость 2, коммент новости 5),
	 * stateCh - индекс в LikesState.chIdToStr (новость 2 -> "n", коммент 5 -> "c").
	 * Возвращает готовый бар, кладёт его вызывающий.
	 */
	public static LinearLayout bar(final JailContext J, final int id, int likes, int disls,
			final int sendType, final int stateCh) {
		LinearLayout bar = new LinearLayout(J.context);
		bar.setOrientation(LinearLayout.HORIZONTAL);

		final Button l = new Button(J.context);
		final Button d = new Button(J.context);
		final ColorStateList def = l.getTextColors();

		paint(l, d, def, id, likes, disls, stateCh);

		l.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				vote(J, l, d, def, id, sendType, stateCh, 0);
			}
		});
		d.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				vote(J, l, d, def, id, sendType, stateCh, 1);
			}
		});

		bar.addView(l);
		bar.addView(d);
		return bar;
	}

	/** Тексты и цвета по счётчикам и по LikesState (-1 лайк, 1 дизлайк). */
	private static void paint(Button l, Button d, ColorStateList def, int id,
			int likes, int disls, int stateCh) {
		String ch = LikesState.chIdToStr.get(Integer.valueOf(stateCh));
		int mine = ch == null ? 0 : LikesState.get(ch, id);

		l.setText("+ " + likes);
		d.setText("- " + disls);
		if (mine == -1) l.setTextColor(0xFF2E7D32);
		else l.setTextColor(def);
		if (mine == 1) d.setTextColor(0xFFC62828);
		else d.setTextColor(def);
	}

	/** POST send/like|dislike. Сервер сам переключает: стоит любая отметка - снимает. */
	private static void vote(final JailContext J, final Button l, final Button d,
			final ColorStateList def, final int id, final int sendType,
			final int stateCh, final int dislike) {
		if (J.context == null) return;
		if (AppState.thisUser.optInt("isActive", 0) != 1) return;
		final Object mounted = J.context;
		Http.go("POST", AppState.sData[1] + (dislike == 1 ? "dislike" : "like") + AppState.php,
				"ide=" + id + "&type=" + sendType, new Http.Done() {
			@Override
			public void done(String data) {
				if (data == null || !data.startsWith("[")) return; // "Access denied" и прочее - молчим
				JSONArray r;
				try {
					r = new JSONArray(data);
				} catch (JSONException e) {
					return;
				}
				LikesState.checker(stateCh, id, dislike); // состояние глобальное, обновляем всегда
				if (J.context != mounted) return;
				paint(l, d, def, id, r.optInt(0, 0), r.optInt(1, 0), stateCh);
			}
		});
	}
}
