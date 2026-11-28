package app.morphe.extension.spotify.patches;

import android.annotation.TargetApi;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ImageDecoder;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.os.Build;

import java.io.FileDescriptor;
import java.io.IOException;
import java.io.InputStream;

/**
 * Replaces the pixels of every decoded image with a dark placeholder and a music note.
 * <p>
 * The patch redirects the app's calls to {@link BitmapFactory}, {@link ImageDecoder}
 * and {@link Drawable} here. The image is still decoded, so the size, the bitmap reuse of image
 * loaders and the error handling all stay as the app expects. Only the pixels are replaced,
 * before the bitmap is returned to the app, so the original image is never shown.
 */
@SuppressWarnings("unused")
public final class BlockImagesPatch {

    /**
     * Spotify's own placeholder gray.
     */
    private static final int BACKGROUND_COLOR = 0xFF282828;

    private static final int ICON_COLOR = 0xFF7F7F7F;

    /**
     * Smaller images get only the background.
     */
    private static final int MIN_ICON_IMAGE_SIZE = 64;

    private BlockImagesPatch() {
    }

    // region BitmapFactory

    public static Bitmap decodeStream(InputStream is) {
        return decodeStream(is, null, null);
    }

    public static Bitmap decodeStream(InputStream is, Rect outPadding, BitmapFactory.Options opts) {
        if (opts != null && opts.inJustDecodeBounds) {
            // Only the size is read, no pixels.
            return BitmapFactory.decodeStream(is, outPadding, opts);
        }

        BitmapFactory.Options options = opts != null ? opts : new BitmapFactory.Options();
        boolean originalMutable = options.inMutable;
        Bitmap.Config originalConfig = options.inPreferredConfig;
        requireMutable(options);
        try {
            return blank(BitmapFactory.decodeStream(is, outPadding, options));
        } finally {
            options.inMutable = originalMutable;
            options.inPreferredConfig = originalConfig;
        }
    }

    public static Bitmap decodeByteArray(byte[] data, int offset, int length) {
        return decodeByteArray(data, offset, length, null);
    }

    public static Bitmap decodeByteArray(byte[] data, int offset, int length, BitmapFactory.Options opts) {
        if (opts != null && opts.inJustDecodeBounds) {
            return BitmapFactory.decodeByteArray(data, offset, length, opts);
        }

        BitmapFactory.Options options = opts != null ? opts : new BitmapFactory.Options();
        boolean originalMutable = options.inMutable;
        Bitmap.Config originalConfig = options.inPreferredConfig;
        requireMutable(options);
        try {
            return blank(BitmapFactory.decodeByteArray(data, offset, length, options));
        } finally {
            options.inMutable = originalMutable;
            options.inPreferredConfig = originalConfig;
        }
    }

    public static Bitmap decodeFile(String pathName) {
        return decodeFile(pathName, null);
    }

    public static Bitmap decodeFile(String pathName, BitmapFactory.Options opts) {
        if (opts != null && opts.inJustDecodeBounds) {
            return BitmapFactory.decodeFile(pathName, opts);
        }

        BitmapFactory.Options options = opts != null ? opts : new BitmapFactory.Options();
        boolean originalMutable = options.inMutable;
        Bitmap.Config originalConfig = options.inPreferredConfig;
        requireMutable(options);
        try {
            return blank(BitmapFactory.decodeFile(pathName, options));
        } finally {
            options.inMutable = originalMutable;
            options.inPreferredConfig = originalConfig;
        }
    }

    public static Bitmap decodeFileDescriptor(FileDescriptor fd) {
        return decodeFileDescriptor(fd, null, null);
    }

    public static Bitmap decodeFileDescriptor(FileDescriptor fd, Rect outPadding, BitmapFactory.Options opts) {
        if (opts != null && opts.inJustDecodeBounds) {
            return BitmapFactory.decodeFileDescriptor(fd, outPadding, opts);
        }

        BitmapFactory.Options options = opts != null ? opts : new BitmapFactory.Options();
        boolean originalMutable = options.inMutable;
        Bitmap.Config originalConfig = options.inPreferredConfig;
        requireMutable(options);
        try {
            return blank(BitmapFactory.decodeFileDescriptor(fd, outPadding, options));
        } finally {
            options.inMutable = originalMutable;
            options.inPreferredConfig = originalConfig;
        }
    }

    /**
     * A mutable bitmap can be painted over in place, without a second bitmap.
     * Hardware bitmaps can never be mutable.
     */
    private static void requireMutable(BitmapFactory.Options options) {
        options.inMutable = true;
        if (Build.VERSION.SDK_INT >= 26 && options.inPreferredConfig == Bitmap.Config.HARDWARE) {
            options.inPreferredConfig = Bitmap.Config.ARGB_8888;
        }
    }

    // endregion

    // region ImageDecoder

    @TargetApi(28)
    public static Bitmap decodeBitmap(ImageDecoder.Source source) throws IOException {
        return blank(ImageDecoder.decodeBitmap(source));
    }

    @TargetApi(28)
    public static Bitmap decodeBitmap(ImageDecoder.Source source,
                                      ImageDecoder.OnHeaderDecodedListener listener) throws IOException {
        return blank(ImageDecoder.decodeBitmap(source, listener));
    }

    @TargetApi(28)
    public static Drawable decodeDrawable(ImageDecoder.Source source) throws IOException {
        return blank(ImageDecoder.decodeDrawable(source));
    }

    @TargetApi(28)
    public static Drawable decodeDrawable(ImageDecoder.Source source,
                                          ImageDecoder.OnHeaderDecodedListener listener) throws IOException {
        return blank(ImageDecoder.decodeDrawable(source, listener));
    }

    // endregion

    // region Drawable

    public static Drawable createFromStream(InputStream is, String srcName) {
        return blank(Drawable.createFromStream(is, srcName));
    }

    public static Drawable createFromPath(String pathName) {
        return blank(Drawable.createFromPath(pathName));
    }

    // endregion

    // region Placeholder

    /**
     * @return The same bitmap painted over if it is mutable, otherwise a new placeholder of the same size.
     */
    private static Bitmap blank(Bitmap bitmap) {
        if (bitmap == null) return null;

        try {
            Bitmap target = bitmap;
            if (!bitmap.isMutable() || bitmap.isRecycled()) {
                target = Bitmap.createBitmap(
                        Math.max(1, bitmap.getWidth()),
                        Math.max(1, bitmap.getHeight()),
                        softwareConfig(bitmap.getConfig()));
                target.setDensity(bitmap.getDensity());
            }
            paintPlaceholder(target);
            return target;
        } catch (Throwable ex) {
            // Never return the original image.
            return tinyPlaceholder();
        }
    }

    /**
     * Animated images and other drawables are replaced by a still placeholder of the same size.
     */
    private static Drawable blank(Drawable drawable) {
        if (drawable == null) return null;

        try {
            Bitmap placeholder;
            if (drawable instanceof BitmapDrawable && ((BitmapDrawable) drawable).getBitmap() != null) {
                Bitmap bitmap = ((BitmapDrawable) drawable).getBitmap();
                placeholder = blank(bitmap);
                if (placeholder == bitmap) {
                    drawable.invalidateSelf();
                    return drawable;
                }
            } else {
                int density = Resources.getSystem().getDisplayMetrics().densityDpi;
                placeholder = Bitmap.createBitmap(
                        Math.max(1, drawable.getIntrinsicWidth()),
                        Math.max(1, drawable.getIntrinsicHeight()),
                        Bitmap.Config.ARGB_8888);
                placeholder.setDensity(density);
                paintPlaceholder(placeholder);
            }

            if (placeholder == null) return null;
            BitmapDrawable result = new BitmapDrawable(Resources.getSystem(), placeholder);
            result.setBounds(drawable.getBounds());
            return result;
        } catch (Throwable ex) {
            Bitmap tiny = tinyPlaceholder();
            return tiny != null ? new BitmapDrawable(Resources.getSystem(), tiny) : null;
        }
    }

    private static Bitmap.Config softwareConfig(Bitmap.Config config) {
        if (config == null) return Bitmap.Config.ARGB_8888;
        if (Build.VERSION.SDK_INT >= 26 && config == Bitmap.Config.HARDWARE) {
            return Bitmap.Config.ARGB_8888;
        }
        return config;
    }

    private static Bitmap tinyPlaceholder() {
        try {
            Bitmap bitmap = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888);
            bitmap.eraseColor(BACKGROUND_COLOR);
            return bitmap;
        } catch (Throwable ex) {
            return null;
        }
    }

    private static void paintPlaceholder(Bitmap bitmap) {
        bitmap.eraseColor(BACKGROUND_COLOR);

        final int width = bitmap.getWidth();
        final int height = bitmap.getHeight();
        if (Math.min(width, height) < MIN_ICON_IMAGE_SIZE
                || bitmap.getConfig() == Bitmap.Config.ALPHA_8) {
            return;
        }

        try {
            drawMusicNote(new Canvas(bitmap), width, height);
        } catch (Throwable ignored) {
            // The background alone is enough.
        }
    }

    private static void drawMusicNote(Canvas canvas, int width, int height) {
        final float size = Math.min(width, height) * 0.40f;
        final float centerX = width / 2f;
        final float centerY = height / 2f;

        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(ICON_COLOR);
        paint.setStyle(Paint.Style.FILL);

        // Note head, a tilted oval.
        final float headWidth = size * 0.46f;
        final float headHeight = size * 0.34f;
        final float headCenterX = centerX - size * 0.16f;
        final float headCenterY = centerY + size * 0.30f;
        canvas.save();
        canvas.rotate(-20f, headCenterX, headCenterY);
        canvas.drawOval(new RectF(
                headCenterX - headWidth / 2f,
                headCenterY - headHeight / 2f,
                headCenterX + headWidth / 2f,
                headCenterY + headHeight / 2f), paint);
        canvas.restore();

        // Stem.
        final float stemWidth = size * 0.10f;
        final float stemRight = headCenterX + headWidth / 2f * 0.94f;
        final float stemTop = centerY - size * 0.50f;
        canvas.drawRect(stemRight - stemWidth, stemTop, stemRight, headCenterY - headHeight * 0.1f, paint);

        // Flag.
        Path flag = new Path();
        flag.moveTo(stemRight - stemWidth, stemTop);
        flag.lineTo(stemRight + size * 0.32f, stemTop + size * 0.16f);
        flag.lineTo(stemRight + size * 0.32f, stemTop + size * 0.36f);
        flag.lineTo(stemRight, stemTop + size * 0.20f);
        flag.close();
        canvas.drawPath(flag, paint);
    }

    // endregion
}
