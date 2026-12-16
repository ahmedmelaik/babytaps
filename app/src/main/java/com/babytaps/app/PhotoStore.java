package com.babytaps.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Arrays;
import java.util.Comparator;

/** Family photos picked by the parent, copied (shrunk and upright) into the app's private storage. */
public final class PhotoStore {
    public static final int MAX = 10;
    private static final int SIDE = 900;

    private PhotoStore() { }

    private static File dir(Context c) {
        File d = new File(c.getFilesDir(), "photos");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    public static File[] list(Context c) {
        File[] f = dir(c).listFiles();
        if (f == null) return new File[0];
        Arrays.sort(f, new Comparator<File>() {
            @Override
            public int compare(File a, File b) {
                return a.getName().compareTo(b.getName());
            }
        });
        return f;
    }

    public static void clear(Context c) {
        for (File f : list(c)) f.delete();
    }

    /** Copies one picked image. Returns false if it could not be read. */
    public static boolean add(Context c, Uri uri) {
        File tmp = new File(c.getCacheDir(), "pick.tmp");
        try {
            InputStream in = c.getContentResolver().openInputStream(uri);
            if (in == null) return false;
            OutputStream out = new FileOutputStream(tmp);
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            in.close();
            out.close();

            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(tmp.getAbsolutePath(), o);
            if (o.outWidth <= 0) return false;
            int sample = 1;
            while (Math.max(o.outWidth, o.outHeight) / (sample * 2) >= SIDE) sample *= 2;
            o = new BitmapFactory.Options();
            o.inSampleSize = sample;
            Bitmap b = BitmapFactory.decodeFile(tmp.getAbsolutePath(), o);
            if (b == null) return false;

            int rot = 0;
            try {
                int ori = new ExifInterface(tmp.getAbsolutePath()).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
                if (ori == ExifInterface.ORIENTATION_ROTATE_90) rot = 90;
                else if (ori == ExifInterface.ORIENTATION_ROTATE_180) rot = 180;
                else if (ori == ExifInterface.ORIENTATION_ROTATE_270) rot = 270;
            } catch (Exception ignored) {
            }
            float scale = Math.min(1f, SIDE / (float) Math.max(b.getWidth(), b.getHeight()));
            if (rot != 0 || scale < 1f) {
                Matrix m = new Matrix();
                m.postScale(scale, scale);
                m.postRotate(rot);
                Bitmap r = Bitmap.createBitmap(b, 0, 0, b.getWidth(), b.getHeight(), m, true);
                if (r != b) b.recycle();
                b = r;
            }
            File[] existing = list(c);
            for (int i = 0; i <= existing.length - MAX; i++) existing[i].delete();
            File dst = new File(dir(c), "p_" + System.currentTimeMillis() + ".jpg");
            FileOutputStream fo = new FileOutputStream(dst);
            b.compress(Bitmap.CompressFormat.JPEG, 88, fo);
            fo.close();
            b.recycle();
            return true;
        } catch (Exception e) {
            return false;
        } finally {
            tmp.delete();
        }
    }
}
