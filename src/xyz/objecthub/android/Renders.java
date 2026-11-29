package xyz.objecthub.android;

import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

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
}
