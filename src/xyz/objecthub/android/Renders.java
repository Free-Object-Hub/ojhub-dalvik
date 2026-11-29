package xyz.objecthub.android;

import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.graphics.Typeface;

import org.json.JSONArray;
import org.json.JSONException;

import static xyz.objecthub.android.Dp.dp;

/**
 * Рендер-логика, вынесенная из PageNews.more().
 * Состояние не держит: всё приходит аргументами, как в Poll.render.
 * Одна функция на список новостей, не «движок».
 */
public final class Renders {
	private Renders() {}

	/**
	 * Отрисовать список новостей в col. data — сырой ответ newsAll (JSON-массив),
	 * page — текущая страница для кнопки «показать больше».
	 * J и col не null (caller проверяет). Ничего не знает про Http и кеш.
	 */
	public static void news(final JailContext J, final LinearLayout col,
			final String data, final int page) {
		if (data == null) {
			TextView t = new TextView(J.context);
			t.setText("network");
			col.addView(t);
			return;
		}

		if (!data.startsWith("[")) {
			TextView t = new TextView(J.context);
			t.setText("proto: " + data);
			col.addView(t);
			return;
		}

		try {
			JSONArray a = new JSONArray(data);

			int n = a.length();
			if (n > 10) n = 10;

			for (int i = 0; i < n; i++) {
				JSONArray item = a.optJSONArray(i);

				LinearLayout row = new LinearLayout(J.context);
				row.setOrientation(LinearLayout.VERTICAL);
				row.setPadding(dp(8), dp(6), dp(8), dp(6));

				TextView title = new TextView(J.context);
				title.setTextSize(18);
				title.setText(item == null ? "" : item.optString(1, ""));

				TextView text = new TextView(J.context);
				text.setText(item == null ? "" : item.optString(2, ""));

				LinearLayout line = new LinearLayout(J.context);
				line.setOrientation(LinearLayout.HORIZONTAL);

				ImageView av = new ImageView(J.context);
				av.setScaleType(ImageView.ScaleType.CENTER_CROP);
				line.addView(av, new LinearLayout.LayoutParams(dp(48), dp(48)));
				ImageLoader.load(av, item == null ? "" : item.optString(11, ""), dp(48));

				LinearLayout texts = new LinearLayout(J.context);
				texts.setOrientation(LinearLayout.VERTICAL);
				texts.setPadding(dp(8), 0, 0, 0);
				texts.addView(title);
				texts.addView(text);
				line.addView(texts, new LinearLayout.LayoutParams(
						0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

				row.addView(line);
				col.addView(row);

				if (item != null) {
					JSONArray poll = item.optJSONArray(12);
					final int newsId = item.optInt(0, 0);
					JSONArray st = item.optJSONArray(8);
					Button cb = new Button(J.context);
					cb.setText("Комментарии (" + (st == null ? 0 : st.optInt(2, 0)) + ")");
					cb.setOnClickListener(new View.OnClickListener() {
						@Override
						public void onClick(View v) {
							PageNewsComms.pageNewsComms(J.id, newsId);
						}
					});
					row.addView(cb);
					if (poll != null && poll.length() > 1) {
						LinearLayout pollBox = new LinearLayout(J.context);
						pollBox.setOrientation(LinearLayout.VERTICAL);
						pollBox.setPadding(dp(8), dp(8), dp(8), dp(8));
						Poll.render(J, pollBox, item.optInt(0, 0), poll);
						row.addView(pollBox);
					}
				}
			}

			if (a.length() > 10) {
				final Button b = new Button(J.context);
				b.setText("показать больше");

				b.setOnClickListener(new View.OnClickListener() {
					@Override
					public void onClick(View v) {
						col.removeView(b);
						PageNews.more(J.id, col, page + 1);
					}
				});

				col.addView(b);
			}
		} catch (JSONException e) {
			TextView t = new TextView(J.context);
			t.setText("json: " + e.getMessage());
			col.addView(t);
		}
	}

	/** Unix-секунды -> "5 мин. 3 сек. назад". Порт timeAgo; tr() ещё нет, строки захардкожены. */
	public static String timeAgo(long ts) {
		long d = System.currentTimeMillis() / 1000 - ts;
		if (d < 0) d = 0;
		if (d < 60) return d + " сек. назад";
		if (d < 3600) return (d / 60) + " мин. " + (d % 60) + " сек. назад";
		if (d < 86400) return (d / 3600) + " ч. " + (d % 3600 / 60) + " мин. назад";
		if (d < 604800) return (d / 86400) + " дн. " + (d % 86400 / 3600) + " ч. назад";
		if (d < 2592000) return (d / 604800) + " нед. " + (d % 604800 / 86400) + " дн. назад";
		if (d < 31536000) return (d / 2592000) + " мес. " + (d % 2592000 / 604800) + " нед. назад";
		return "больше года назад";
	}

	/**
	 * Лайк/дизлайк. sendType - type для send/like (новость 2, коммент новости 5),
	 * stateCh - индекс в LikesState.chIdToStr (новость 2 -> "n", коммент 5 -> "c").
	 * Перерисовывает себя в box, как Poll.render.
	 */
	public static void likeBar(final JailContext J, final LinearLayout box, final int id,
			int likes, int disls, final int sendType, final int stateCh) {
		box.removeAllViews();
		box.setOrientation(LinearLayout.HORIZONTAL);

		String ch = LikesState.chIdToStr.get(Integer.valueOf(stateCh));
		int mine = ch == null ? 0 : LikesState.get(ch, id); // -1 лайк, 1 дизлайк

		Button l = new Button(J.context);
		l.setText("+ " + likes);
		if (mine == -1) l.setTextColor(0xFF2E7D32);
		l.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				vote(J, box, id, sendType, stateCh, 0);
			}
		});

		Button d = new Button(J.context);
		d.setText("- " + disls);
		if (mine == 1) d.setTextColor(0xFFC62828);
		d.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				vote(J, box, id, sendType, stateCh, 1);
			}
		});

		box.addView(l);
		box.addView(d);
	}

	/** POST send/like|dislike. Сервер сам переключает: стоит любая отметка - снимает. */
	private static void vote(final JailContext J, final LinearLayout box, final int id,
			final int sendType, final int stateCh, final int dislike) {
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
				likeBar(J, box, id, r.optInt(0, 0), r.optInt(1, 0), sendType, stateCh);
			}
		});
	}

	/** Новость целиком (полный текст, без обрезки) для PageNewsComms. Markdown пока нет - plain. */
	public static void newsFull(final JailContext J, final LinearLayout box, final JSONArray item) {
		final int newsId = item.optInt(0, 0);

		TextView title = new TextView(J.context);
		title.setTextSize(20);
		title.setTypeface(null, Typeface.BOLD);
		title.setText(item.optString(1, ""));

		TextView who = new TextView(J.context);
		who.setTextSize(12);
		who.setText(item.optString(6, "") + " - " + item.optString(4, "")
				+ ", " + timeAgo(item.optLong(7, 0)));

		LinearLayout line = new LinearLayout(J.context);
		line.setOrientation(LinearLayout.HORIZONTAL);

		ImageView av = new ImageView(J.context);
		av.setScaleType(ImageView.ScaleType.CENTER_CROP);
		line.addView(av, new LinearLayout.LayoutParams(dp(48), dp(48)));
		ImageLoader.load(av, item.optString(11, ""), dp(48));

		LinearLayout texts = new LinearLayout(J.context);
		texts.setOrientation(LinearLayout.VERTICAL);
		texts.setPadding(dp(8), 0, 0, 0);
		texts.addView(title);
		texts.addView(who);
		line.addView(texts, new LinearLayout.LayoutParams(
				0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

		TextView text = new TextView(J.context);
		text.setText(item.optString(2, ""));
		text.setPadding(0, dp(8), 0, dp(8));

		box.addView(line);
		box.addView(text);

		JSONArray poll = item.optJSONArray(12);
		if (poll != null && poll.length() > 1) {
			LinearLayout pollBox = new LinearLayout(J.context);
			pollBox.setOrientation(LinearLayout.VERTICAL);
			pollBox.setPadding(dp(8), dp(8), dp(8), dp(8));
			Poll.render(J, pollBox, newsId, poll);
			box.addView(pollBox);
		}

		JSONArray st = item.optJSONArray(8); // [likes, dislikes, comms]
		LinearLayout bar = new LinearLayout(J.context);
		box.addView(bar);
		likeBar(J, bar, newsId, st == null ? 0 : st.optInt(0, 0),
				st == null ? 0 : st.optInt(1, 0), 2, 2);
	}

	/**
	 * Страница комментариев: до 10 штук, 11-й элемент = есть следующая страница.
	 * В tag строки лежит ID комментария (PageNewsComms.compose по нему понимает,
	 * что отправилось).
	 */
	public static void comms(final JailContext J, final LinearLayout col,
			final JSONArray a, final int newsId, final int page) {
		int n = a.length();
		if (n > 10) n = 10;
		int shown = 0;

		for (int i = 0; i < n; i++) {
			JSONArray item = a.optJSONArray(i);
			if (item == null) continue;
			int id = item.optInt(0, 0);

			LinearLayout row = new LinearLayout(J.context);
			row.setOrientation(LinearLayout.VERTICAL);
			row.setPadding(dp(8), dp(8), dp(8), dp(8));
			row.setTag(Integer.valueOf(id));

			TextView name = new TextView(J.context);
			name.setTextSize(16);
			name.setTypeface(null, Typeface.BOLD);
			name.setText(item.optString(1, ""));

			TextView when = new TextView(J.context);
			when.setTextSize(12);
			when.setText(timeAgo(item.optLong(6, 0)));

			TextView text = new TextView(J.context);
			text.setText(item.optString(2, ""));
			text.setPadding(0, dp(4), 0, dp(4));

			JSONArray st = item.optJSONArray(5); // [likes, dislikes]
			LinearLayout bar = new LinearLayout(J.context);
			likeBar(J, bar, id, st == null ? 0 : st.optInt(0, 0),
					st == null ? 0 : st.optInt(1, 0), 5, 5);

			row.addView(name);
			row.addView(when);
			row.addView(text);
			row.addView(bar);
			col.addView(row);

			View sep = new View(J.context);
			sep.setBackgroundColor(0x33888888);
			col.addView(sep, new LinearLayout.LayoutParams(
					ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));

			shown++;
		}

		if (shown == 0 && page == 0) {
			TextView t = new TextView(J.context);
			t.setText("Комментариев пока нет");
			t.setPadding(dp(8), dp(8), dp(8), dp(8));
			col.addView(t);
			return;
		}

		if (a.length() > 10) {
			final Button b = new Button(J.context);
			b.setText("показать больше");
			b.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					col.removeView(b);
					PageNewsComms.more(J.id, col, newsId, page + 1);
				}
			});
			col.addView(b);
		}
	}
}
