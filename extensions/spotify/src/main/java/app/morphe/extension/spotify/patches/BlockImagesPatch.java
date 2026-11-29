package app.morphe.extension.spotify.patches;

import android.annotation.TargetApi;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ImageDecoder;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;

import java.io.FileDescriptor;
import java.io.IOException;
import java.io.InputStream;

/**
 * Makes every image decode fail, as if the app had no access to images.
 * <p>
 * The patch redirects the app's calls to {@link BitmapFactory}, {@link ImageDecoder}
 * and {@link Drawable} here. Reading only the image size is still allowed, but the pixels are never
 * decoded, so the app shows its own fallback instead of the image.
 */
@SuppressWarnings("unused")
public final class BlockImagesPatch {

    private BlockImagesPatch() {
    }

    // region BitmapFactory

    public static Bitmap decodeStream(InputStream is) {
        return null;
    }

    public static Bitmap decodeStream(InputStream is, Rect outPadding, BitmapFactory.Options opts) {
        if (opts != null && opts.inJustDecodeBounds) {
            return BitmapFactory.decodeStream(is, outPadding, opts);
        }
        return null;
    }

    public static Bitmap decodeByteArray(byte[] data, int offset, int length) {
        return null;
    }

    public static Bitmap decodeByteArray(byte[] data, int offset, int length, BitmapFactory.Options opts) {
        if (opts != null && opts.inJustDecodeBounds) {
            return BitmapFactory.decodeByteArray(data, offset, length, opts);
        }
        return null;
    }

    public static Bitmap decodeFile(String pathName) {
        return null;
    }

    public static Bitmap decodeFile(String pathName, BitmapFactory.Options opts) {
        if (opts != null && opts.inJustDecodeBounds) {
            return BitmapFactory.decodeFile(pathName, opts);
        }
        return null;
    }

    public static Bitmap decodeFileDescriptor(FileDescriptor fd) {
        return null;
    }

    public static Bitmap decodeFileDescriptor(FileDescriptor fd, Rect outPadding, BitmapFactory.Options opts) {
        if (opts != null && opts.inJustDecodeBounds) {
            return BitmapFactory.decodeFileDescriptor(fd, outPadding, opts);
        }
        return null;
    }

    // endregion

    // region ImageDecoder

    @TargetApi(28)
    public static Bitmap decodeBitmap(ImageDecoder.Source source) throws IOException {
        throw new IOException("Images are blocked");
    }

    @TargetApi(28)
    public static Bitmap decodeBitmap(ImageDecoder.Source source,
                                      ImageDecoder.OnHeaderDecodedListener listener) throws IOException {
        throw new IOException("Images are blocked");
    }

    @TargetApi(28)
    public static Drawable decodeDrawable(ImageDecoder.Source source) throws IOException {
        throw new IOException("Images are blocked");
    }

    @TargetApi(28)
    public static Drawable decodeDrawable(ImageDecoder.Source source,
                                          ImageDecoder.OnHeaderDecodedListener listener) throws IOException {
        throw new IOException("Images are blocked");
    }

    // endregion

    // region Drawable

    public static Drawable createFromStream(InputStream is, String srcName) {
        return null;
    }

    public static Drawable createFromPath(String pathName) {
        return null;
    }

    // endregion
}
