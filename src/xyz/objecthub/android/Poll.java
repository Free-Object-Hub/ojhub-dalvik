package xyz.objecthub.android;

import android.app.Activity;
import android.graphics.Typeface;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import static xyz.objecthub.android.Dp.dp;

/**
 * Опрос под новостью. Порт pollRender/pollSubmit/pollSubmitMulti из ojhub.js.
 *
 * Маска моего голоса живёт в LikesState.polls (pollMine/pollSetMine).
 * Отправка: POST sData[0]+"polls/vote"+php, тело newsId=..&mask=..
 * Ответ: "-N" - ошибка (-3: опрос закрылся пока смотрели),
 *        "[...]" - свежие счётчики по опциям.
 *
 * Админских кнопок (results/stop/customs) нет: логики авторства в клиенте
 * ещё нет, портировать нечего.
 */
public final class Poll {
	private Poll() {}

	/**
	 * Перерисовать опрос внутри box. Зовётся из PageNews при разборе новости
	 * и снова после голосования (без перезагрузки страницы).
	 */
	public static void render(final JailContext J, final LinearLayout box,
			final int newsId, final JSONArray poll) {
		if (J == null || J.context == null) return;
		box.removeAllViews();
		if (poll == null || poll.length() < 2) return;

		final JSONObject cfg = poll.optJSONObject(0);
		if (cfg == null) return;

		// m и c сервер может отдать числом (1), boolean (true) или не отдать вовсе
		final boolean multi = cfg.optBoolean("m", false) || cfg.optInt("m", 0) == 1;
		final boolean closed = cfg.optBoolean("c", false) || cfg.optInt("c", 0) == 1;
		final JSONArray res = cfg.optJSONArray("r");
		final int mask = LikesState.pollMine(newsId);
		final boolean canVote = !closed && AppState.thisUser.optInt("isActive", 0) == 1;
		// h=0: счётчики в payload есть всегда, но показываем после голоса
		// или закрытия - как в вебе (косметика, чтобы не спойлерить)
		final boolean showRes = res != null && (mask != 0 || closed);
		int total = 0;
		if (showRes) {
			for (int i = 0; i < res.length(); i++) total += res.optInt(i, 0);
		}

		TextView title = new TextView(J.context);
		title.setText("Опрос");
		title.setTextSize(16);
		title.setTypeface(null, Typeface.BOLD);
		box.addView(title);

		// для multi: собираем чекбоксы, чтобы прочитать по кнопке "Отправить".
		// Индекс в массиве = индекс опции (i-1), не порядок добавления:
		// так маска совпадёт с серверной.
		final CheckBox[] checks = multi ? new CheckBox[poll.length() - 1] : null;
		// для single: RadioGroup, иначе клик по одной опции не снимет другую
		RadioGroup radios = multi ? null : new RadioGroup(J.context);

		for (int i = 1; i < poll.length(); i++) {
			final int optIdx = i - 1;
			final String opt = poll.optString(i, "");
			final boolean mine = ((mask >> optIdx) & 1) != 0;

			if (canVote && multi) {
				CheckBox cb = new CheckBox(J.context);
				cb.setText(opt);
				cb.setChecked(mine);
				checks[optIdx] = cb;
				box.addView(cb);
			} else if (canVote && radios != null) {
				RadioButton rb = new RadioButton(J.context);
				rb.setText(opt);
				rb.setId(optIdx + 1); // non-zero: RadioGroup по id находит выбранный
				rb.setChecked(mine);   // до addView - listener'а ещё нет
				radios.addView(rb);
			} else {
				TextView t = new TextView(J.context);
				t.setText((mine ? "✓ " : "") + opt);
				box.addView(t);
			}

			if (showRes) {
				int cnt = res.optInt(optIdx, 0);
				int pct = total > 0 ? (int) Math.round(cnt * 100.0 / total) : 0;

				TextView num = new TextView(J.context);
				num.setText(cnt + " (" + pct + "%)");
				num.setTextSize(12);
				box.addView(num);

				// полоса: два View с весами pct и 100-pct.
				// ProgressBar на API 19 без XML ведёт себя непредсказуемо.
				LinearLayout bar = new LinearLayout(J.context);
				bar.setOrientation(LinearLayout.HORIZONTAL);
				if (pct > 0) {
					View fill = new View(J.context);
					fill.setBackgroundColor(0xFF3F51B5);
					bar.addView(fill, new LinearLayout.LayoutParams(0, dp(6), pct / 100f));
				}
				if (pct < 100) {
					View rest = new View(J.context);
					rest.setBackgroundColor(0xFFDDDDDD);
					bar.addView(rest, new LinearLayout.LayoutParams(0, dp(6), (100 - pct) / 100f));
				}
				box.addView(bar);
			}
		}

		if (canVote && radios != null) {
			// после mount: setChecked(mine) listener не дёрнул,
			// а клик по непроверенной - голосует сразу (аналог onclick на radio в вебе)
			radios.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
				@Override
				public void onCheckedChanged(RadioGroup group, int checkedId) {
					if (checkedId <= 0) return;
					submit(J, box, newsId, poll, 1 << (checkedId - 1));
				}
			});
			box.addView(radios);
		}

		if (canVote && multi) {
			Button b = new Button(J.context);
			b.setText("Отправить");
			b.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					int m = 0;
					for (int k = 0; k < checks.length; k++) {
						if (checks[k] != null && checks[k].isChecked()) m |= 1 << k;
					}
					submit(J, box, newsId, poll, m);
				}
			});
			box.addView(b);
		}

		if (canVote && mask != 0) {
			Button b = new Button(J.context);
			b.setText("Отменить голос");
			b.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					submit(J, box, newsId, poll, 0);
				}
			});
			box.addView(b);
		}

		if (closed) {
			box.addView(note(J, "Опрос завершён"));
		} else if (AppState.thisUser.optInt("isActive", 0) != 1) {
			box.addView(note(J, "Войдите, чтобы голосовать"));
		} else if (res == null && mask != 0) {
			box.addView(note(J, "Результаты скрыты"));
		}

		if (showRes) {
			box.addView(note(J, "Всего: " + total));
		}
	}

	private static TextView note(JailContext J, String text) {
		TextView t = new TextView(J.context);
		t.setText(text);
		t.setTextSize(12);
		return t;
	}

	/**
	 * POST /content/polls/vote.php. mask=0 - отмена голоса.
	 * Колбэк в UI-потоке. Поворот/смена Activity - bail: страницу уже пересоздали.
	 */
	private static void submit(final JailContext J, final LinearLayout box,
			final int newsId, final JSONArray poll, final int mask) {
		final Activity mounted = J.context;
		if (mounted == null) return;
		String body = "newsId=" + newsId + "&mask=" + mask;
		Http.go("POST", AppState.sData[0] + "polls/vote" + AppState.php, body,
				new Http.Done() {
			@Override
			public void done(String data) {
				if (J.context != mounted) return; // ушли с Activity
				if (data == null) return;         // сеть упала, страница как была

				if (data.length() > 0 && data.charAt(0) == '-') {
					if ("-3".equals(data)) {
						// закрылся, пока смотрели: пометить и перерисовать
						try {
							poll.getJSONObject(0).put("c", 1);
						} catch (JSONException ignored) {}
						render(J, box, newsId, poll);
					}
					// прочие "-N" в вебе - megaAlert; у нас молчим
					return;
				}

				LikesState.pollSetMine(newsId, mask);
				if (data.length() > 0 && data.charAt(0) == '[') {
					try {
						poll.getJSONObject(0).put("r", new JSONArray(data));
					} catch (JSONException ignored) {}
				}
				render(J, box, newsId, poll);
			}
		});
	}
}
