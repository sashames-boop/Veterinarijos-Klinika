package lt.veterinarija.app;

import android.graphics.*;
import android.os.Bundle;
import android.widget.*;

public class PhotoActivity extends BaseActivity {
    private int photoId;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (isFinishing())
            return;
        photoId = getIntent().getIntExtra("photoId", 0);
        screen(getString(R.string.photo_title), this::load);
        load();
    }

    private void load() {
        request(() -> {
            byte[] bytes = api.photo(photoId);
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(bytes, 0, bytes.length, bounds);
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inSampleSize = 1;
            while (Math.max(bounds.outWidth, bounds.outHeight) / options.inSampleSize > 2000)
                options.inSampleSize *= 2;
            Bitmap bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.length, options);

            if (bitmap == null)
                throw new java.io.IOException(getString(R.string.error_read_photo));
            return bitmap;
        }, bitmap -> {
            ImageView image = new ImageView(this);
            image.setImageBitmap(bitmap);
            image.setAdjustViewBounds(true);
            image.setContentDescription(getString(R.string.photo_description));
            ScrollView scroll = new ScrollView(this);
            scroll.addView(image);
            body(scroll);
        });
    }
}
