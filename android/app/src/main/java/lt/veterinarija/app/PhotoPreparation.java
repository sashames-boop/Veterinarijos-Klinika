package lt.veterinarija.app;

import android.content.ContentResolver;
import android.graphics.*;
import androidx.exifinterface.media.ExifInterface;
import android.net.Uri;

import java.io.*;


final class PhotoPreparation {
    private PhotoPreparation() {
    }

    static byte[] jpeg(ContentResolver resolver, Uri uri) throws IOException {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        try (InputStream input = resolver.openInputStream(uri)) {
            if (input == null)
                throw new IOException("The photo is unavailable.");
            BitmapFactory.decodeStream(input, null, options);
        }
        if (options.outWidth <= 0 || options.outHeight <= 0)
            throw new IOException("Could not read the photo.");
        options.inSampleSize = 1;
        while (Math.max(options.outWidth, options.outHeight) / options.inSampleSize > 1800)
            options.inSampleSize *= 2;
        options.inJustDecodeBounds = false;
        Bitmap image;
        try (InputStream input = resolver.openInputStream(uri)) {
            image = BitmapFactory.decodeStream(input, null, options);
        }
        if (image == null)
            throw new IOException("Unsupported image format.");
        try {
            int orientation = ExifInterface.ORIENTATION_NORMAL;
            try (InputStream input = resolver.openInputStream(uri)) {
                orientation = new ExifInterface(input).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            } catch (IOException ignored) {
            }
            Matrix matrix = new Matrix();
            switch (orientation) {
                case ExifInterface.ORIENTATION_ROTATE_90:
                    matrix.postRotate(90);
                    break;
                case ExifInterface.ORIENTATION_ROTATE_180:
                    matrix.postRotate(180);
                    break;
                case ExifInterface.ORIENTATION_ROTATE_270:
                    matrix.postRotate(270);
                    break;
                case ExifInterface.ORIENTATION_FLIP_HORIZONTAL:
                    matrix.postScale(-1, 1);
                    break;
                case ExifInterface.ORIENTATION_FLIP_VERTICAL:
                    matrix.postScale(1, -1);
                    break;
                case ExifInterface.ORIENTATION_TRANSPOSE:
                    matrix.postRotate(90);
                    matrix.postScale(-1, 1);
                    break;
                case ExifInterface.ORIENTATION_TRANSVERSE:
                    matrix.postRotate(270);
                    matrix.postScale(-1, 1);
                    break;
            }
            if (!matrix.isIdentity()) {
                Bitmap rotated = Bitmap.createBitmap(image, 0, 0, image.getWidth(), image.getHeight(), matrix, true);
                if (rotated != image) {
                    image.recycle();
                    image = rotated;
                }
            }
            try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
                if (!image.compress(Bitmap.CompressFormat.JPEG, 85, out))
                    throw new IOException("Could not prepare the JPEG image.");
                if (out.size() > 5 * 1024 * 1024)
                    throw new IOException("The photo exceeds 5 MB.");
                return out.toByteArray();
            }
        } finally {
            image.recycle();
        }
    }
}
