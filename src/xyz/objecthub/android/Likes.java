package xyz.objecthub.android;

import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.graphics.Typeface;

import org.json.JSONArray;
import org.json.JSONException;

public final class Likes {
	private Likes() {}
	/** POST send/like|dislike. Сервер сам переключает: стоит любая отметка - снимает. */
	static void vote(final JailContext J, final LinearLayout box, final int id,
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
				Renders.likeBar(J, box, id, r.optInt(0, 0), r.optInt(1, 0), sendType, stateCh);
			}
		});
	}
}
