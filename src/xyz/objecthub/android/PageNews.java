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

	public static void more(final int jId, final LinearLayout col, final int page) {
		Http.cached(AppState.sData[0] + "newsAll" + AppState.php + "?page=" + page, new Http.Done() {
			@Override
			public void done(String data) {
				JailContext J = JailRuntime.live(jId);
				if (J == null) return;
				if (!J.link.search().startsWith("?news")) return;

				Renders.news(J, col, data, page);
			}
		});
	}
}
