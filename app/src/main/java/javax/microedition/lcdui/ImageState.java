package javax.microedition.lcdui;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/* JADX INFO: loaded from: classes13.dex */
final class ImageState {
    private static final Paint SRC = new Paint();

    static {
        SRC.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC));
    }

    private ImageState() {
    }

    static final class Data {
        int h;
        byte[] mat;
        boolean mutable;
        byte[] png;
        int scale;
        int w;

        Data() {
        }
    }

    static void write(Image img, DataOutputStream out) throws IOException {
        Bitmap b = img.getBitmap();
        boolean ok = (b == null || b.isRecycled()) ? false : true;
        out.writeInt(img.getScale());
        out.writeBoolean(img.isMutable());
        out.writeInt(ok ? b.getWidth() : 0);
        out.writeInt(ok ? b.getHeight() : 0);
        byte[] bArrPng = null;
        blob(out, ok ? png(b) : null);
        blob(out, bArrPng);
    }

    private static byte[] png(Bitmap b) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream(Math.max(1024, (b.getWidth() * b.getHeight()) / 2));
        if (!b.compress(Bitmap.CompressFormat.PNG, 100, bos)) {
            throw new IOException("gagal menyimpan gambar");
        }
        return bos.toByteArray();
    }

    private static void blob(DataOutputStream out, byte[] d) throws IOException {
        if (d == null) {
            out.writeInt(-1);
        } else {
            out.writeInt(d.length);
            out.write(d);
        }
    }

    static Data read(DataInputStream in) throws IOException {
        Data d = new Data();
        d.scale = in.readInt();
        d.mutable = in.readBoolean();
        d.w = in.readInt();
        d.h = in.readInt();
        d.png = readBlob(in);
        d.mat = readBlob(in);
        return d;
    }

    private static byte[] readBlob(DataInputStream in) throws IOException {
        int n = in.readInt();
        if (n < 0) {
            return null;
        }
        byte[] b = new byte[n];
        in.readFully(b);
        return b;
    }

    static boolean compatible(Data d, Object live) {
        if (!(live instanceof Image) || !d.mutable || d.png == null || d.png.length == 0) {
            return false;
        }
        Image im = (Image) live;
        Bitmap b = im.getBitmap();
        return im.isMutable() && b != null && !b.isRecycled() && b.getWidth() == d.w && b.getHeight() == d.h && im.getScale() == d.scale;
    }

    static Image create(Data d) throws IOException {
        if (d.png == null || d.png.length == 0) {
            return null;
        }
        return Image.fromState(decode(d.png, d.mutable), d.scale);
    }

    static void paint(Image live, Data d) throws IOException {
        new android.graphics.Canvas(live.getBitmap()).drawBitmap(decode(d.png, false), 0.0f, 0.0f, SRC);
    }

    private static Bitmap decode(byte[] data, boolean mutable) throws IOException {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inPreferredConfig = Bitmap.Config.ARGB_8888;
        o.inMutable = mutable;
        o.inScaled = false;
        Bitmap b = BitmapFactory.decodeByteArray(data, 0, data.length, o);
        if (b == null) {
            throw new IOException("gambar di state rusak");
        }
        if (mutable && !b.isMutable()) {
            Bitmap c = b.copy(Bitmap.Config.ARGB_8888, true);
            b.recycle();
            return c;
        }
        return b;
    }
}
