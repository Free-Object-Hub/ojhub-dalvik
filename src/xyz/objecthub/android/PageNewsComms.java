package xyz.objecthub.android;

import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.graphics.Typeface;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;

import static xyz.objecthub.android.Dp.dp;

/**
 * Новость целиком + комментарии. Порт getNewsWithComments / helperComments.
 * Верстка в Renders (newsFull, comms, comm, likeBar), здесь только сеть.
 * Страница рисуется заново на каждый createRoot: newsC идёт через Http.cached,
 * а любой POST (комментарий, лайк) сбрасывает кеш целиком.
 */
public final class PageNewsComms {
	private PageNewsComms() {}

	public static void pageNewsComms(final int jId, final int newsId) {
		JailContext J = JailRuntime.live(jId);
		if (J == null) return;
		J.link.set("newscomms=" + newsId);
		J.helperMain.removeAllViews();

		ScrollView sv = new ScrollView(J.context);

		LinearLayout col = new LinearLayout(J.context);
		col.setOrientation(LinearLayout.VERTICAL);
		col.setPadding(dp(8), dp(8), dp(8), dp(8));

		final LinearLayout head = new LinearLayout(J.context);
		head.setOrientation(LinearLayout.VERTICAL);
		final LinearLayout composeBox = new LinearLayout(J.context);
		composeBox.setOrientation(LinearLayout.VERTICAL);
		final LinearLayout list = new LinearLayout(J.context);
		list.setOrientation(LinearLayout.VERTICAL);

		final View line = new View(J.context);
		line.setBackgroundColor(0xAA888888);
		line.setVisibility(View.GONE);
		final TextView hdr = new TextView(J.context);
		hdr.setText("Комментарии");
		hdr.setTextSize(18);
		hdr.setTypeface(null, Typeface.BOLD);
		hdr.setPadding(0, dp(12), 0, dp(4));
		hdr.setVisibility(View.GONE);

		col.addView(head);
		col.addView(line, new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, dp(2)));
		col.addView(hdr);
		col.addView(composeBox);
		col.addView(list);

		sv.addView(col, new ViewGroup.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT,
				ViewGroup.LayoutParams.WRAP_CONTENT));
		J.helperMain.addView(sv, new FrameLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT,
				ViewGroup.LayoutParams.MATCH_PARENT));

		Http.cached(AppState.sData[0] + "newsC" + AppState.php + "?id=" + newsId, new Http.Done() {
			@Override
			public void done(String data) {
				JailContext live = JailRuntime.live(jId);
				if (live == null) return;
				if (!live.link.search().startsWith("?newscomms")) return;
				if (head.getContext() != live.context) return; // страницу уже пересоздали

				if (data == null) {
					head.addView(note(live, "network"));
					return;
				}
				if (data.equals("[\"NONE\"]")) {
					head.addView(note(live, "Новость не найдена"));
					return;
				}
				if (!data.startsWith("{")) {
					head.addView(note(live, "proto: " + data));
					return;
				}
				try {
					JSONObject o = new JSONObject(data);
					JSONObject g = o.optJSONObject("gdps");
					JSONArray item = g == null ? null : g.optJSONArray("n" + newsId);
					if (item == null) {
						head.addView(note(live, "Новость не найдена"));
						return;
					}
					Renders.newsFull(live, head, item);
					line.setVisibility(View.VISIBLE);
					hdr.setVisibility(View.VISIBLE);
					compose(live, composeBox, list, newsId);
					JSONArray comms = o.optJSONArray("comments");
					Renders.comms(live, list, comms == null ? new JSONArray() : comms, newsId, 0);
				} catch (JSONException e) {
					head.addView(note(live, "json: " + e.getMessage()));
				}
			}
		});
	}

	/** Следующая страница комментариев. Зовёт Renders.comms по кнопке «показать больше». */
	public static void more(final int jId, final LinearLayout col, final int newsId, final int page) {
		Http.cached(AppState.sData[0] + "fetchComms" + AppState.php
				+ "?id=" + newsId + "&type=3&page=" + page, new Http.Done() {
			@Override
			public void done(String data) {
				JailContext J = JailRuntime.live(jId);
				if (J == null) return;
				if (!J.link.search().startsWith("?newscomms")) return;
				if (col.getContext() != J.context) return;

				if (data == null || !data.startsWith("[")) {
					col.addView(note(J, data == null ? "network" : "proto: " + data));
					return;
				}
				try {
					Renders.comms(J, col, new JSONArray(data), newsId, page);
				} catch (JSONException e) {
					col.addView(note(J, "json: " + e.getMessage()));
				}
			}
		});
	}

	/** Поле ввода + «Отправить». POST send/comment.php, в ответ первая страница комментариев. */
	private static void compose(final JailContext J, final LinearLayout box,
			final LinearLayout list, final int newsId) {
		if (AppState.thisUser.optInt("isActive", 0) != 1) {
			box.addView(note(J, "Войдите, чтобы комментировать"));
			return;
		}
		final EditText et = new EditText(J.context);
		et.setHint("Комментарий");
		et.setMinLines(2);
		final Button send = new Button(J.context);
		send.setText("Отправить");
		box.addView(et);
		box.addView(send);

		send.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				String text = et.getText().toString().trim();
				String enc;
				int bytes;
				try {
					bytes = text.getBytes("UTF-8").length;
					enc = URLEncoder.encode(text, "UTF-8");
				} catch (UnsupportedEncodingException e) {
					return;
				}
				// сервер: меньше 10 БАЙТ после санитайза = "-4"; кириллица 2 байта на символ
				if (bytes < 10) {
					et.setError("Минимум 10 байт (кириллица - 2 байта на символ)");
					return;
				}
				// ID самого свежего комментария на экране: по нему понимаем, создался ли новый
				int top = 0;
				if (list.getChildCount() > 0 && list.getChildAt(0).getTag() instanceof Integer)
					top = ((Integer) list.getChildAt(0).getTag()).intValue();
				final int topId = top;

				send.setEnabled(false);
				Http.go("POST", AppState.sData[1] + "comment" + AppState.php,
						"ide=" + newsId + "&type=3&text=" + enc, new Http.Done() {
					@Override
					public void done(String data) {
						if (J.context != et.getContext()) return; // страницу пересоздали
						send.setEnabled(true);

						if (data == null) {
							et.setError("Сеть недоступна");
							return;
						}
						if (!data.startsWith("[")) {
							et.setError(data.equals("-4") ? "Слишком короткий" : data);
							return;
						}
						JSONArray a;
						try {
							a = new JSONArray(data);
						} catch (JSONException e) {
							et.setError("json: " + e.getMessage());
							return;
						}
						JSONArray first = a.optJSONArray(0);
						boolean posted = first != null
								&& first.optInt(3, -1) == AppState.thisUser.optInt("ID", 0)
								&& first.optInt(0, 0) > topId;

						list.removeAllViews();
						Renders.comms(J, list, a, newsId, 0);

						if (posted) et.setText("");
						else et.setError("Не отправлено: комментировать можно раз в 5 минут");
					}
				});
			}
		});
	}

	private static TextView note(JailContext J, String text) {
		TextView t = new TextView(J.context);
		t.setText(text);
		t.setPadding(0, dp(8), 0, dp(8));
		return t;
	}
}
