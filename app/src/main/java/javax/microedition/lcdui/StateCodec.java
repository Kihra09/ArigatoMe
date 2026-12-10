package javax.microedition.lcdui;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.nio.charset.StandardCharsets;

/* JADX INFO: loaded from: classes13.dex */
public final class StateCodec {
    private static final Object KEEP = new Object();
    private static final int MAGIC = 1244812115;
    private static final int T_BOX = 4;
    private static final int T_IMG = 11;
    private static final int T_LIST = 7;
    private static final int T_MAP = 8;
    private static final int T_NULL = 0;
    private static final int T_OARR = 6;
    private static final int T_OBJ = 9;
    private static final int T_PARR = 5;
    private static final int T_PRIM = 2;
    private static final int T_REF = 1;
    private static final int T_SKIP = 10;
    private static final int T_STR = 3;
    private static final int VERSION = 3;

    public interface Filter {
        boolean skipClass(Class<?> c);

        boolean skipField(Field f);
    }

    public static final class Report {
        public int leaves;
        public int objects;
        public int skipped;
        public final java.util.List<String> warnings = new ArrayList();
    }

    private StateCodec() {
    }

    public static class DefaultFilter implements Filter {
        private static final String[] PREFIX = {"java.", "javax.", "android.", "androidx.", "dalvik.", "kotlin.", "org.", "com.android.", "sun.", "libcore.", "ru.playsoftware.", "ru.woesss.", "io.reactivex."};
        private final Set<String> exclude;

        public DefaultFilter(Set<String> exclude) {
            this.exclude = exclude == null ? Collections.emptySet() : exclude;
        }

        @Override // javax.microedition.lcdui.StateCodec.Filter
        public boolean skipClass(Class<?> c) {
            String n = c.getName();
            if (this.exclude.contains(n)) {
                return true;
            }
            for (String p : PREFIX) {
                if (n.startsWith(p)) {
                    return true;
                }
            }
            return false;
        }

        @Override // javax.microedition.lcdui.StateCodec.Filter
        public boolean skipField(Field f) {
            return this.exclude.contains(f.getDeclaringClass().getName() + "#" + f.getName());
        }
    }

    public static byte[] capture(java.util.List<Class<?>> roots, Filter filter, Report rep) throws IOException {
        return capture(roots, filter, rep, null);
    }

    /** Like capture, but also saves the given live objects (the MIDlet, the current screen) with everything they reach. */
    public static byte[] capture(java.util.List<Class<?>> roots, Filter filter, Report rep, Object[] extras) throws IOException {
        if (rep == null) {
            rep = new Report();
        }
        W w = new W(filter, rep);
        DataOutputStream out = w.out;
        out.writeInt(MAGIC);
        out.writeInt(extras == null ? 3 : 4);
        out.writeInt(roots.size());
        for (Class<?> c : roots) {
            out.writeUTF(c.getName());
            java.util.List<Field> fs = new ArrayList<>();
            java.util.List<Object> vals = new ArrayList<>();
            try {
                for (Field f : staticFields(c, filter)) {
                    Object v = f.get(null);
                    fs.add(f);
                    vals.add(v);
                }
            } catch (Throwable t) {
                // a class that cannot be read (missing API, failed static init) is saved without fields
                fs.clear();
                vals.clear();
            }
            out.writeInt(fs.size());
            for (int fi = 0; fi < fs.size(); fi++) {
                Field f = fs.get(fi);
                out.writeUTF(f.getName() + ":" + f.getType().getName());
                w.value(vals.get(fi), f.getType());
            }
        }
        if (extras != null) {
            out.writeInt(extras.length);
            for (Object ex : extras) {
                w.value(ex, Object.class);
            }
        }
        out.flush();
        return w.bytes.toByteArray();
    }

    private static final class W {
        final Filter filter;
        final Report rep;
        final ByteArrayOutputStream bytes = new ByteArrayOutputStream(65536);
        final DataOutputStream out = new DataOutputStream(this.bytes);
        final IdentityHashMap<Object, Integer> ids = new IdentityHashMap<>();

        W(Filter filter, Report rep) {
            this.filter = filter;
            this.rep = rep;
        }

        void value(Object v, Class<?> declared) throws IOException {
            if (declared.isPrimitive()) {
                char k = StateCodec.kindOf(declared);
                this.out.writeByte(2);
                this.out.writeChar(k);
                prim(k, v);
                this.rep.leaves++;
                return;
            }
            if (v == null) {
                this.out.writeByte(0);
                return;
            }
            Class<?> c = v.getClass();
            if (c == String.class) {
                byte[] b = ((String) v).getBytes(StandardCharsets.UTF_8);
                this.out.writeByte(3);
                this.out.writeInt(b.length);
                this.out.write(b);
                return;
            }
            char bk = StateCodec.boxKind(c);
            if (bk != 0) {
                this.out.writeByte(4);
                this.out.writeChar(bk);
                prim(bk, v);
                return;
            }
            Integer known = this.ids.get(v);
            if (known != null) {
                this.out.writeByte(1);
                this.out.writeInt(known.intValue());
                return;
            }
            if (c.isArray()) {
                Class<?> ct = c.getComponentType();
                this.ids.put(v, Integer.valueOf(this.ids.size()));
                int n = Array.getLength(v);
                if (ct.isPrimitive()) {
                    char k2 = StateCodec.kindOf(ct);
                    this.out.writeByte(5);
                    this.out.writeChar(k2);
                    this.out.writeInt(n);
                    primArray(k2, v, n);
                    this.rep.leaves += n;
                    return;
                }
                this.out.writeByte(6);
                this.out.writeUTF(ct.getName());
                this.out.writeInt(n);
                for (int i = 0; i < n; i++) {
                    value(Array.get(v, i), ct);
                }
                return;
            }
            if ((v instanceof java.util.List) && c.getName().startsWith("java.util.")) {
                this.ids.put(v, Integer.valueOf(this.ids.size()));
                Object[] items = ((java.util.List) v).toArray();
                this.out.writeByte(7);
                this.out.writeUTF(c.getName());
                this.out.writeInt(items.length);
                for (Object o : items) {
                    value(o, Object.class);
                }
                return;
            }
            if ((v instanceof Map) && c.getName().startsWith("java.util.")) {
                this.ids.put(v, Integer.valueOf(this.ids.size()));
                java.util.List<Map.Entry<?, ?>> es = new ArrayList<>();
                synchronized (v) {
                    for (Object e : ((Map<?, ?>) v).entrySet()) {
                        es.add((Map.Entry<?, ?>) e);
                    }
                }
                this.out.writeByte(8);
                this.out.writeUTF(c.getName());
                this.out.writeInt(es.size());
                for (Map.Entry<?, ?> e2 : es) {
                    value(e2.getKey(), Object.class);
                    value(e2.getValue(), Object.class);
                }
                return;
            }
            if (v instanceof Image) {
                this.ids.put(v, Integer.valueOf(this.ids.size()));
                this.out.writeByte(11);
                ImageState.write((Image) v, this.out);
                this.rep.leaves++;
                return;
            }
            if (this.filter.skipClass(c)) {
                this.out.writeByte(10);
                this.rep.skipped++;
                if (this.rep.warnings.size() < 50) {
                    this.rep.warnings.add("dilewati: " + c.getName());
                    return;
                }
                return;
            }
            this.ids.put(v, Integer.valueOf(this.ids.size()));
            this.rep.objects++;
            java.util.List<Field> fs = StateCodec.instanceFields(c, this.filter);
            this.out.writeByte(9);
            this.out.writeUTF(c.getName());
            this.out.writeInt(fs.size());
            for (Field f : fs) {
                this.out.writeUTF(f.getDeclaringClass().getName() + "#" + f.getName() + ":" + f.getType().getName());
                try {
                    value(f.get(v), f.getType());
                } catch (IllegalAccessException e3) {
                    throw new IOException(e3);
                }
            }
        }

        void prim(char k, Object v) throws IOException {
            switch (k) {
                case 'B':
                    this.out.writeByte(((Byte) v).byteValue());
                    return;
                case 'C':
                    this.out.writeChar(((Character) v).charValue());
                    return;
                case 'D':
                    this.out.writeDouble(((Double) v).doubleValue());
                    return;
                case 'F':
                    this.out.writeFloat(((Float) v).floatValue());
                    return;
                case 'I':
                    this.out.writeInt(((Integer) v).intValue());
                    return;
                case 'J':
                    this.out.writeLong(((Long) v).longValue());
                    return;
                case 'S':
                    this.out.writeShort(((Short) v).shortValue());
                    return;
                case 'Z':
                    this.out.writeBoolean(((Boolean) v).booleanValue());
                    return;
                default:
                    throw new IOException("kind " + k);
            }
        }

        void primArray(char k, Object a, int n) throws IOException {
            switch (k) {
                case 'B':
                    this.out.write((byte[]) a, 0, n);
                    return;
                case 'C':
                    char[] x = (char[]) a;
                    for (int i = 0; i < n; i++) {
                        this.out.writeChar(x[i]);
                    }
                    return;
                case 'D':
                    double[] x2 = (double[]) a;
                    for (int i2 = 0; i2 < n; i2++) {
                        this.out.writeDouble(x2[i2]);
                    }
                    return;
                case 'F':
                    float[] x3 = (float[]) a;
                    for (int i3 = 0; i3 < n; i3++) {
                        this.out.writeFloat(x3[i3]);
                    }
                    return;
                case 'I':
                    int[] x4 = (int[]) a;
                    for (int i4 = 0; i4 < n; i4++) {
                        this.out.writeInt(x4[i4]);
                    }
                    return;
                case 'J':
                    long[] x5 = (long[]) a;
                    for (int i5 = 0; i5 < n; i5++) {
                        this.out.writeLong(x5[i5]);
                    }
                    return;
                case 'S':
                    short[] x6 = (short[]) a;
                    for (int i6 = 0; i6 < n; i6++) {
                        this.out.writeShort(x6[i6]);
                    }
                    return;
                case 'Z':
                    boolean[] x7 = (boolean[]) a;
                    for (int i7 = 0; i7 < n; i7++) {
                        this.out.writeBoolean(x7[i7]);
                    }
                    return;
                default:
                    throw new IOException("kind " + k);
            }
        }
    }

    public static void restore(byte[] data, ClassLoader loader, Filter filter, Report rep) throws IllegalAccessException, IOException {
        restore(data, loader, filter, rep, null);
    }

    public static void restore(byte[] data, ClassLoader loader, Filter filter, Report rep, Object[] liveExtras) throws IllegalAccessException, IOException {
        Object v;
        Report rep2 = rep == null ? new Report() : rep;
        R r = new R(new DataInputStream(new ByteArrayInputStream(data)), loader, filter);
        DataInputStream in = r.in;
        if (in.readInt() != MAGIC) {
            throw new IOException("bukan file state");
        }
        int version = in.readInt();
        if (version != 3 && version != 4) {
            throw new IOException("versi state tidak cocok");
        }
        int nRoots = in.readInt();
        java.util.List<Field> rootFields = new ArrayList<>();
        java.util.List<Node> rootNodes = new ArrayList<>();
        for (int i = 0; i < nRoots; i++) {
            Class<?> c = r.classFor(in.readUTF());
            Map<String, Field> fm = new HashMap<>();
            for (Field f : staticFields(c, filter)) {
                fm.put(f.getName() + ":" + f.getType().getName(), f);
            }
            int nf = in.readInt();
            for (int j = 0; j < nf; j++) {
                rootFields.add(fm.get(in.readUTF()));
                rootNodes.add(r.parse());
            }
        }
        java.util.List<Node> extraNodes = new ArrayList<>();
        if (version == 4) {
            int ne = in.readInt();
            for (int i = 0; i < ne; i++) {
                extraNodes.add(r.parse());
            }
        }
        IdentityHashMap<Object, Boolean> used = new IdentityHashMap<>();
        for (int pass = 0; pass < 16; pass++) {
            r.changed = false;
            ArrayDeque<Object[]> q = new ArrayDeque<>();
            for (int i2 = 0; i2 < rootNodes.size(); i2++) {
                Field f2 = rootFields.get(i2);
                Object live = null;
                if (f2 != null) {
                    try {
                        live = f2.get(null);
                    } catch (IllegalAccessException e) {
                        throw new IOException(e);
                    }
                }
                q.add(new Object[]{rootNodes.get(i2), live});
            }
            for (int ei = 0; ei < extraNodes.size(); ei++) {
                q.add(new Object[]{extraNodes.get(ei), liveExtras != null && ei < liveExtras.length ? liveExtras[ei] : null});
            }
            while (!q.isEmpty()) {
                Object[] p = q.poll();
                r.bind((Node) p[0], p[1], used, q);
            }
            if (!r.changed) {
                break;
            }
        }
        for (Node n : r.all) {
            r.create(n);
        }
        for (Node n2 : r.all) {
            r.apply(n2);
        }
        for (int i3 = 0; i3 < rootNodes.size(); i3++) {
            Field f3 = rootFields.get(i3);
            if (f3 != null && !Modifier.isFinal(f3.getModifiers()) && (v = r.resolve(rootNodes.get(i3))) != KEEP) {
                try {
                    if (f3.getType().isPrimitive() || f3.get(null) != v) {
                        f3.set(null, v);
                    }
                } catch (IllegalAccessException e2) {
                    throw new IOException(e2);
                }
            }
        }
        rep2.objects = r.all.size();
    }

    private static final class Node {
        boolean bound;
        Class<?> cls;
        int id;
        String[] keys;
        Node[] kids;
        char kind;
        int n;
        Object obj;
        int refId;
        int tag;
        Object val;

        private Node() {
            this.id = -1;
        }
    }

    private static final class R {
        boolean changed;
        final Filter filter;
        final DataInputStream in;
        final ClassLoader loader;
        final java.util.List<Node> all = new ArrayList();
        final Map<Class<?>, Map<String, Field>> fieldCache = new HashMap();

        R(DataInputStream in, ClassLoader loader, Filter filter) {
            this.in = in;
            this.loader = loader;
            this.filter = filter;
        }

        Class<?> classFor(String name) throws IOException {
            try {
                return Class.forName(name, false, this.loader);
            } catch (ClassNotFoundException e) {
                throw new IOException("kelas tidak ada (versi game beda?): " + name);
            }
        }

        Node register(Node n) {
            n.id = this.all.size();
            this.all.add(n);
            return n;
        }

        Node parse() throws IOException {
            Node n = new Node();
            n.tag = this.in.readUnsignedByte();
            switch (n.tag) {
                case 0:
                case 10:
                    return n;
                case 1:
                    n.refId = this.in.readInt();
                    return n;
                case 2:
                case 4:
                    n.kind = this.in.readChar();
                    n.val = readPrim(n.kind);
                    return n;
                case 3:
                    byte[] b = new byte[this.in.readInt()];
                    this.in.readFully(b);
                    n.val = new String(b, StandardCharsets.UTF_8);
                    return n;
                case 5:
                    register(n);
                    n.kind = this.in.readChar();
                    n.n = this.in.readInt();
                    n.cls = StateCodec.primClass(n.kind);
                    Object arr = Array.newInstance(n.cls, n.n);
                    readPrimArray(n.kind, arr, n.n);
                    n.val = arr;
                    return n;
                case 6:
                    register(n);
                    n.cls = classFor(this.in.readUTF());
                    n.n = this.in.readInt();
                    n.kids = new Node[n.n];
                    for (int i = 0; i < n.n; i++) {
                        n.kids[i] = parse();
                    }
                    return n;
                case 7:
                    register(n);
                    n.cls = classFor(this.in.readUTF());
                    n.n = this.in.readInt();
                    n.kids = new Node[n.n];
                    for (int i2 = 0; i2 < n.n; i2++) {
                        n.kids[i2] = parse();
                    }
                    return n;
                case 8:
                    register(n);
                    n.cls = classFor(this.in.readUTF());
                    n.n = this.in.readInt();
                    n.kids = new Node[n.n * 2];
                    for (int i3 = 0; i3 < n.n * 2; i3++) {
                        n.kids[i3] = parse();
                    }
                    return n;
                case 9:
                    register(n);
                    n.cls = classFor(this.in.readUTF());
                    n.n = this.in.readInt();
                    n.keys = new String[n.n];
                    n.kids = new Node[n.n];
                    for (int i4 = 0; i4 < n.n; i4++) {
                        n.keys[i4] = this.in.readUTF();
                        n.kids[i4] = parse();
                    }
                    return n;
                case 11:
                    register(n);
                    n.val = ImageState.read(this.in);
                    return n;
                default:
                    throw new IOException("tag tidak dikenal: " + n.tag);
            }
        }

        boolean compatible(Node n, Object live) {
            switch (n.tag) {
                case 5:
                    return live.getClass().isArray() && live.getClass().getComponentType() == n.cls && Array.getLength(live) == n.n;
                case 6:
                    return (live instanceof Object[]) && live.getClass().getComponentType() == n.cls && ((Object[]) live).length == n.n;
                case 7:
                    return (live instanceof java.util.List) && live.getClass() == n.cls;
                case 8:
                    return (live instanceof Map) && live.getClass() == n.cls;
                case 9:
                    return live.getClass() == n.cls;
                case 10:
                default:
                    return false;
                case 11:
                    return ImageState.compatible((ImageState.Data) n.val, live);
            }
        }

        void bind(Node occ, Object live, IdentityHashMap<Object, Boolean> used, ArrayDeque<Object[]> q) throws IOException {
            char c = 1;
            boolean isRef = occ.tag == 1;
            Node n = isRef ? this.all.get(occ.refId) : occ;
            if (n.id < 0) {
                return;
            }
            if (!n.bound && live != null && !used.containsKey(live) && compatible(n, live)) {
                take(n, live, used);
                this.changed = true;
            }
            if (isRef) {
                return;
            }
            Object src = n.bound ? n.obj : null;
            try {
                switch (n.tag) {
                    case 6:
                        for (int i = 0; i < n.n; i++) {
                            q.add(new Object[]{n.kids[i], src != null ? ((Object[]) src)[i] : null});
                        }
                        return;
                    case 7:
                        java.util.List<?> old = src != null ? new ArrayList<>((java.util.List) src) : Collections.emptyList();
                        int i2 = 0;
                        while (i2 < n.n) {
                            q.add(new Object[]{n.kids[i2], i2 < old.size() ? old.get(i2) : null});
                            i2++;
                        }
                        return;
                    case 8:
                        Map<?, ?> old2 = src != null ? new HashMap<>((Map) src) : Collections.emptyMap();
                        int i3 = 0;
                        while (i3 < n.n) {
                            Node k = n.kids[i3 * 2];
                            Object[] objArr = new Object[2];
                            objArr[0] = k;
                            objArr[c] = null;
                            q.add(objArr);
                            Object ov = (k.tag == 3 || k.tag == 4) ? old2.get(k.val) : null;
                            q.add(new Object[]{n.kids[(i3 * 2) + 1], ov});
                            i3++;
                            c = 1;
                        }
                        return;
                    case 9:
                        Map<String, Field> fm = fieldMap(n.cls);
                        for (int i4 = 0; i4 < n.n; i4++) {
                            Field f = fm.get(n.keys[i4]);
                            q.add(new Object[]{n.kids[i4], (src == null || f == null) ? null : f.get(src)});
                        }
                        return;
                    default:
                        return;
                }
            } catch (IllegalAccessException e) {
                throw new IOException(e);
            }
        }

        void take(Node n, Object live, IdentityHashMap<Object, Boolean> used) {
            n.obj = live;
            n.bound = true;
            used.put(live, Boolean.TRUE);
        }

        void create(Node n) throws IOException {
            if (n.obj != null) return; // already bound to the live object
            switch (n.tag) {
                case 5:
                    n.obj = n.val;
                    break;
                case 6:
                    n.obj = Array.newInstance(n.cls, n.n);
                    break;
                case 7:
                case 8:
                case 9:
                    n.obj = StateCodec.instantiate(n.cls);
                    break;
                case 11:
                    n.obj = ImageState.create((ImageState.Data) n.val);
                    break;
            }
        }

        Object resolve(Node k) {
            switch (k.tag) {
                case 0:
                    return null;
                case 1:
                    return this.all.get(k.refId).obj;
                case 2:
                case 3:
                case 4:
                    return k.val;
                case 5:
                case 6:
                case 7:
                case 8:
                case 9:
                default:
                    return k.obj;
                case 10:
                    return StateCodec.KEEP;
            }
        }

        void apply(Node n) throws IOException {
            try {
                switch (n.tag) {
                    case 5:
                        if (n.bound) {
                            System.arraycopy(n.val, 0, n.obj, 0, n.n);
                        }
                        return;
                    case 6:
                        Object[] arr = (Object[]) n.obj;
                        for (int i = 0; i < n.n; i++) {
                            Object v = resolve(n.kids[i]);
                            if (v != StateCodec.KEEP && arr[i] != v) {
                                arr[i] = v;
                            }
                        }
                        return;
                    case 7:
                        java.util.List<Object> l = (java.util.List) n.obj;
                        java.util.List<Object> items = new ArrayList<>(n.n);
                        java.util.List<Object> before;
                        synchronized (l) {
                            before = new ArrayList<>(l);
                        }
                        int at = 0;
                        for (Node node : n.kids) {
                            Object v2 = resolve(node);
                            if (v2 == StateCodec.KEEP) {
                                if (at < before.size()) items.add(before.get(at));
                            } else {
                                items.add(v2);
                            }
                            at++;
                        }
                        synchronized (l) {
                            l.clear();
                            l.addAll(items);
                        }
                        return;
                    case 8:
                        Map<Object, Object> m = (Map) n.obj;
                        Map<Object, Object> linkedHashMap = new LinkedHashMap<>();
                        for (int i2 = 0; i2 < n.n; i2++) {
                            Object k = resolve(n.kids[i2 * 2]);
                            Object v3 = resolve(n.kids[(i2 * 2) + 1]);
                            if (k == StateCodec.KEEP) continue;
                            if (v3 == StateCodec.KEEP) {
                                if (!m.containsKey(k)) continue;
                                v3 = m.get(k);
                            }
                            linkedHashMap.put(k, v3);
                        }
                        synchronized (m) {
                            m.clear();
                            m.putAll(linkedHashMap);
                        }
                        return;
                    case 9:
                        Map<String, Field> fm = fieldMap(n.cls);
                        for (int i3 = 0; i3 < n.n; i3++) {
                            Field f = fm.get(n.keys[i3]);
                            Object v4 = resolve(n.kids[i3]);
                            if (f != null && v4 != StateCodec.KEEP && (f.getType().isPrimitive() || f.get(n.obj) != v4)) {
                                f.set(n.obj, v4);
                            }
                        }
                        return;
                    case 10:
                    default:
                        return;
                    case 11:
                        if (n.bound) {
                            ImageState.paint((Image) n.obj, (ImageState.Data) n.val);
                        }
                        return;
                }
            } catch (IllegalAccessException e) {
                throw new IOException(e);
            }
        }

        Map<String, Field> fieldMap(Class<?> c) {
            Map<String, Field> m = this.fieldCache.get(c);
            if (m == null) {
                m = new HashMap();
                for (Field f : StateCodec.instanceFields(c, this.filter)) {
                    m.put(f.getDeclaringClass().getName() + "#" + f.getName() + ":" + f.getType().getName(), f);
                }
                this.fieldCache.put(c, m);
            }
            return m;
        }

        Object readPrim(char k) throws IOException {
            switch (k) {
                case 'B':
                    return Byte.valueOf(this.in.readByte());
                case 'C':
                    return Character.valueOf(this.in.readChar());
                case 'D':
                    return Double.valueOf(this.in.readDouble());
                case 'F':
                    return Float.valueOf(this.in.readFloat());
                case 'I':
                    return Integer.valueOf(this.in.readInt());
                case 'J':
                    return Long.valueOf(this.in.readLong());
                case 'S':
                    return Short.valueOf(this.in.readShort());
                case 'Z':
                    return Boolean.valueOf(this.in.readBoolean());
                default:
                    throw new IOException("kind " + k);
            }
        }

        void readPrimArray(char k, Object a, int n) throws IOException {
            switch (k) {
                case 'B':
                    this.in.readFully((byte[]) a, 0, n);
                    return;
                case 'C':
                    char[] x = (char[]) a;
                    for (int i = 0; i < n; i++) {
                        x[i] = this.in.readChar();
                    }
                    return;
                case 'D':
                    double[] x2 = (double[]) a;
                    for (int i2 = 0; i2 < n; i2++) {
                        x2[i2] = this.in.readDouble();
                    }
                    return;
                case 'F':
                    float[] x3 = (float[]) a;
                    for (int i3 = 0; i3 < n; i3++) {
                        x3[i3] = this.in.readFloat();
                    }
                    return;
                case 'I':
                    int[] x4 = (int[]) a;
                    for (int i4 = 0; i4 < n; i4++) {
                        x4[i4] = this.in.readInt();
                    }
                    return;
                case 'J':
                    long[] x5 = (long[]) a;
                    for (int i5 = 0; i5 < n; i5++) {
                        x5[i5] = this.in.readLong();
                    }
                    return;
                case 'S':
                    short[] x6 = (short[]) a;
                    for (int i6 = 0; i6 < n; i6++) {
                        x6[i6] = this.in.readShort();
                    }
                    return;
                case 'Z':
                    boolean[] x7 = (boolean[]) a;
                    for (int i7 = 0; i7 < n; i7++) {
                        x7[i7] = this.in.readBoolean();
                    }
                    return;
                default:
                    throw new IOException("kind " + k);
            }
        }
    }

    public static Map<String, String> flatten(java.util.List<Class<?>> roots, Filter filter, int maxLeaves) {
        Map<String, String> out = new LinkedHashMap<>();
        IdentityHashMap<Object, Boolean> seen = new IdentityHashMap<>();
        for (Class<?> c : roots) {
            for (Field f : staticFields(c, filter)) {
                try {
                    flat(out, seen, c.getName() + "#" + f.getName(), f.get(null), f.getType(), filter, maxLeaves);
                } catch (IllegalAccessException ignored) {
                }
            }
        }
        return out;
    }

    private static void flat(Map<String, String> out, IdentityHashMap<Object, Boolean> seen, String path, Object v, Class<?> declared, Filter filter, int max) {
        int i = max;
        if (out.size() >= i) {
            return;
        }
        if (v == null) {
            out.put(path, "null");
            return;
        }
        Class<?> c = v.getClass();
        if (declared.isPrimitive() || c == String.class || boxKind(c) != 0) {
            out.put(path, String.valueOf(v));
            return;
        }
        if (seen.put(v, Boolean.TRUE) != null) {
            out.put(path, "ref");
            return;
        }
        if (c.isArray()) {
            Class<?> ct = c.getComponentType();
            int n = Array.getLength(v);
            if (ct.isPrimitive()) {
                out.put(path, n + ":" + primArrayHash(v));
                return;
            }
            out.put(path + ".len", String.valueOf(n));
            int i2 = 0;
            while (i2 < n) {
                flat(out, seen, path + "[" + i2 + "]", Array.get(v, i2), ct, filter, i);
                i2++;
                i = max;
            }
            return;
        }
        if (!(v instanceof java.util.List) || !c.getName().startsWith("java.util.")) {
            Filter filter2 = filter;
            if ((v instanceof Map) && c.getName().startsWith("java.util.")) {
                out.put(path + ".size", String.valueOf(((Map) v).size()));
                return;
            }
            if (filter2.skipClass(c)) {
                out.put(path, "skip");
                return;
            }
            for (Field f : instanceFields(c, filter2)) {
                try {
                    flat(out, seen, path + "." + f.getName(), f.get(v), f.getType(), filter2, max);
                } catch (IllegalAccessException e) {
                }
                filter2 = filter;
            }
            return;
        }
        Object[] items = ((java.util.List) v).toArray();
        out.put(path + ".size", String.valueOf(items.length));
        for (int i3 = 0; i3 < items.length; i3++) {
            flat(out, seen, path + "[" + i3 + "]", items[i3], Object.class, filter, max);
        }
    }

    private static int primArrayHash(Object a) {
        if (a instanceof int[]) {
            return Arrays.hashCode((int[]) a);
        }
        if (a instanceof byte[]) {
            return Arrays.hashCode((byte[]) a);
        }
        if (a instanceof short[]) {
            return Arrays.hashCode((short[]) a);
        }
        if (a instanceof long[]) {
            return Arrays.hashCode((long[]) a);
        }
        if (a instanceof char[]) {
            return Arrays.hashCode((char[]) a);
        }
        if (a instanceof boolean[]) {
            return Arrays.hashCode((boolean[]) a);
        }
        return a instanceof float[] ? Arrays.hashCode((float[]) a) : Arrays.hashCode((double[]) a);
    }

    @SafeVarargs
    public static Set<String> dynamicRoots(Map<String, String>... snaps) {
        Set<String> roots = new LinkedHashSet<>();
        for (int i = 1; i < snaps.length; i++) {
            Set<String> keys = new HashSet<>(snaps[i - 1].keySet());
            keys.addAll(snaps[i].keySet());
            for (String k : keys) {
                String a = snaps[i - 1].get(k);
                String b = snaps[i].get(k);
                if (a == null) {
                    if (b != null) {
                        roots.add(rootOf(k));
                    }
                } else if (!a.equals(b)) {
                    roots.add(rootOf(k));
                }
            }
        }
        return roots;
    }

    private static String rootOf(String path) {
        int h = path.indexOf(35);
        if (h < 0) {
            return path;
        }
        int end = path.length();
        for (int i = h + 1; i < path.length(); i++) {
            char ch = path.charAt(i);
            if (ch == '.' || ch == '[') {
                end = i;
                break;
            }
        }
        return path.substring(0, end);
    }

    private static java.util.List<Field> staticFields(Class<?> c, Filter filter) {
        java.util.List<Field> r = new ArrayList<>();
        for (Field f : c.getDeclaredFields()) {
            int m = f.getModifiers();
            if (Modifier.isStatic(m) && !f.isSynthetic() && !filter.skipField(f) && (!Modifier.isFinal(m) || !f.getType().isPrimitive())) {
                f.setAccessible(true);
                r.add(f);
            }
        }
        return r;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static java.util.List<Field> instanceFields(Class<?> c, Filter filter) {
        java.util.List<Field> r = new ArrayList<>();
        for (Class<?> k = c; k != null && k != Object.class && !filter.skipClass(k); k = k.getSuperclass()) {
            for (Field f : k.getDeclaredFields()) {
                int m = f.getModifiers();
                if (!Modifier.isStatic(m) && !Modifier.isTransient(m) && !filter.skipField(f)) {
                    f.setAccessible(true);
                    r.add(f);
                }
            }
        }
        return r;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static Object instantiate(Class<?> c) throws IOException {
        try {
            if (!c.getName().startsWith("java.")) {
                // game classes: never run their constructors (they may start threads or load files)
                Class<?> uc = Class.forName("sun.misc.Unsafe");
                Field uf = uc.getDeclaredField("theUnsafe");
                uf.setAccessible(true);
                return uc.getMethod("allocateInstance", Class.class).invoke(uf.get(null), c);
            }
            Constructor<?> k = c.getDeclaredConstructor(new Class[0]);
            k.setAccessible(true);
            return k.newInstance(new Object[0]);
        } catch (Exception e) {
            try {
                Class<?> uc = Class.forName("sun.misc.Unsafe");
                Field uf = uc.getDeclaredField("theUnsafe");
                uf.setAccessible(true);
                Object unsafe = uf.get(null);
                return uc.getMethod("allocateInstance", Class.class).invoke(unsafe, c);
            } catch (Exception e2) {
                throw new IOException("cannot create " + c.getName() + ": " + e2);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static char kindOf(Class<?> t) {
        if (t == Integer.TYPE) {
            return 'I';
        }
        if (t == Long.TYPE) {
            return 'J';
        }
        if (t == Short.TYPE) {
            return 'S';
        }
        if (t == Byte.TYPE) {
            return 'B';
        }
        if (t == Character.TYPE) {
            return 'C';
        }
        if (t == Boolean.TYPE) {
            return 'Z';
        }
        return t == Float.TYPE ? 'F' : 'D';
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static Class<?> primClass(char k) {
        switch (k) {
            case 'B':
                return Byte.TYPE;
            case 'C':
                return Character.TYPE;
            case 'F':
                return Float.TYPE;
            case 'I':
                return Integer.TYPE;
            case 'J':
                return Long.TYPE;
            case 'S':
                return Short.TYPE;
            case 'Z':
                return Boolean.TYPE;
            default:
                return Double.TYPE;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static char boxKind(Class<?> c) {
        if (c == Integer.class) {
            return 'I';
        }
        if (c == Long.class) {
            return 'J';
        }
        if (c == Short.class) {
            return 'S';
        }
        if (c == Byte.class) {
            return 'B';
        }
        if (c == Character.class) {
            return 'C';
        }
        if (c == Boolean.class) {
            return 'Z';
        }
        if (c == Float.class) {
            return 'F';
        }
        return c == Double.class ? 'D' : (char) 0;
    }
}
