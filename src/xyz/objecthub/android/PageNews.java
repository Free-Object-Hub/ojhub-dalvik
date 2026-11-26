package xyz.objecthub.android;

import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.CheckBox;
import android.widget.RadioGroup;
import android.widget.RadioButton;

import org.json.JSONObject;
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

						// Poll renderer (initial implementation)
						if (item != null) {
							JSONArray poll = item.optJSONArray(12);

							if (poll != null && poll.length() > 1) {
								JSONObject pollCfg = poll.optJSONObject(0);
								boolean multi = pollCfg != null &&
										(pollCfg.optBoolean("m", false) ||
										 pollCfg.optInt("m", 0) == 1);

								boolean closed = pollCfg != null &&
										pollCfg.optInt("c", 0) == 1;

								LinearLayout pollBox = new LinearLayout(J.context);
								pollBox.setOrientation(LinearLayout.VERTICAL);
								pollBox.setPadding(dp(8), dp(8), dp(8), dp(8));

								TextView pollTitle = new TextView(J.context);
								pollTitle.setText("Опрос");
								pollTitle.setTextSize(16);
								pollTitle.setTypeface(null, android.graphics.Typeface.BOLD);
								pollBox.addView(pollTitle);

								// Аналог GHE: !closed && thisUser.isActive === 1
								boolean canVote = !closed && AppState.thisUser.optInt("isActive", 1) == 1;

								if (multi) {
									for (int k = 1; k < poll.length(); k++) {
										if (canVote) {
											CheckBox option = new CheckBox(J.context);
											option.setText(poll.optString(k, ""));
											pollBox.addView(option);
										} else {
											TextView optionText = new TextView(J.context);
											optionText.setText(poll.optString(k, ""));
											pollBox.addView(optionText);
										}
									}
								} else {
									for (int k = 1; k < poll.length(); k++) {
										if (canVote) {
											RadioButton option = new RadioButton(J.context);
											option.setText(poll.optString(k, ""));
											pollBox.addView(option);
										} else {
											TextView optionText = new TextView(J.context);
											optionText.setText(poll.optString(k, ""));
											pollBox.addView(optionText);
										}
									}
								}

								row.addView(pollBox);
							}
						}
					}

					// Если пришло больше, чем рисуем, значит есть ещё страница:
					// добавляем кнопку "показать больше" в самый конец.
					if (a.length() > 10) {
						// final - потому что используем b внутри onClick.
						final Button b = new Button(J.context);
						b.setText("показать больше");

						// Что делать по нажатию.
						// MIOBOMB: выглядит как замыкание, я не люблю замыкания
						b.setOnClickListener(new View.OnClickListener() {
							@Override
							public void onClick(View v) {
								// Сначала убираем саму кнопку, чтобы её
								// нельзя было нажать дважды, пока грузится.
								col.removeView(b);
								// И просим следующую страницу.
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
