package xyz.objecthub.android;

import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONException;

import static xyz.objecthub.android.Dp.dp;

public final class PageNews {
	private PageNews() {}

	public static void pageNews(final int jId) {
		JailContext J = JailRuntime.live(jId);
		if (J == null) return;
		J.link.set("news");
		J.helperMain.removeAllViews();

		ScrollView sv = new ScrollView(J.context);

		LinearLayout col = new LinearLayout(J.context);
		col.setOrientation(LinearLayout.VERTICAL);

		sv.addView(col, new ViewGroup.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT,
				ViewGroup.LayoutParams.WRAP_CONTENT));

		J.helperMain.addView(sv, new FrameLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT,
				ViewGroup.LayoutParams.MATCH_PARENT));
		more(jId, col, 0);
	}

	private static void more(final int jId, final LinearLayout col, final int page) {
		Http.cached(AppState.sData[0] + "newsAll" + AppState.php + "?page=" + page, new Http.Done() {
			@Override
			public void done(String data) {
				JailContext J = JailRuntime.live(jId);
				if (J == null) return;
				if (!J.link.search().startsWith("?news")) return;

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

						// Опрос: рендер и голосование в Poll.java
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

					// Если пришло больше, чем рисуем, значит есть ещё страница:
					// добавляем кнопку "показать больше" в самый конец.
					if (a.length() > 10) {
						final Button b = new Button(J.context);
						b.setText("показать больше");

						b.setOnClickListener(new View.OnClickListener() {
							@Override
							public void onClick(View v) {
								col.removeView(b);
								more(jId, col, page + 1);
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
		});
	}
}
