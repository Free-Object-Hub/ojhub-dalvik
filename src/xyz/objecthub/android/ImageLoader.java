package xyz.objecthub.android;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.LruCache;
import android.widget.ImageView;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** Картинки: загрузка в Exec.IMG, результат в UI. Кеш только в памяти. */
public final class ImageLoader {
	// 1/8 heap, в КБ. Приватный кеш загрузчика, а не глобал приложения
	private static final LruCache<String, Bitmap> cache = new LruCache<String, Bitmap>(
			(int) (Runtime.getRuntime().maxMemory() / 1024 / 8)) {
		@Override
		protected int sizeOf(String k, Bitmap b) {
			return b.getRowBytes() * b.getHeight() / 1024;
		}
	};

	private ImageLoader() {}

	/** Только UI-поток. sizePx - нужная сторона, например dp(48). */
	public static void load(final ImageView iv, final String url, final int sizePx) {
		iv.setImageBitmap(null);
		iv.setTag(url);
		if (url == null || url.length() == 0) return;

		Bitmap hit = cache.get(url);
		if (hit != null) {
			iv.setImageBitmap(hit);
			return;
		}

		Exec.IMG.execute(new Runnable() {
			@Override
			public void run() {
				final Bitmap bm = fetch(url, sizePx);
				if (bm == null) return;
				Exec.UI.post(new Runnable() {
					@Override
					public void run() {
						cache.put(url, bm);
						// ImageView мог уйти или получить другой URL
						if (url.equals(iv.getTag())) iv.setImageBitmap(bm);
					}
				});
			}
		});
	}

	private static Bitmap fetch(String url, int sizePx) {
		HttpURLConnection c = null;
		try {
			c = (HttpURLConnection) new URL(url).openConnection();
			c.setConnectTimeout(Http.CONNECT_MS);
			c.setReadTimeout(Http.READ_MS);
			InputStream in = c.getInputStream();
			ByteArrayOutputStream out = new ByteArrayOutputStream();
			byte[] buf = new byte[8192];
			int n;
			while ((n = in.read(buf)) >= 0) out.write(buf, 0, n);
			in.close();
			byte[] d = out.toByteArray();

			BitmapFactory.Options o = new BitmapFactory.Options();
			o.inJustDecodeBounds = true;
			BitmapFactory.decodeByteArray(d, 0, d.length, o);
			int s = 1;
			while (o.outWidth / (s * 2) >= sizePx && o.outHeight / (s * 2) >= sizePx) s *= 2;
			o.inJustDecodeBounds = false;
			o.inSampleSize = s;
			return BitmapFactory.decodeByteArray(d, 0, d.length, o);
		} catch (Exception e) {
			return null;
		} finally {
			if (c != null) c.disconnect();
		}
	}
}
