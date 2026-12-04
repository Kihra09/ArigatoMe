/*
 * Copyright 2015-2016 Nickolay Savchenko
 * Copyright 2017-2021 Nikita Shakarun
 * Copyright 2020-2023 Yury Kharchenko
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package javax.microedition.shell;

import android.util.Log;

import net.lingala.zip4j.model.FileHeader;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;

import dalvik.system.DexClassLoader;
import ru.playsoftware.j2meloader.BuildConfig;
import ru.playsoftware.j2meloader.config.Config;
import ru.playsoftware.j2meloader.util.FileUtils;
import ru.playsoftware.j2meloader.util.IOUtils;
import ru.woesss.util.zip.ZipFile;

public class AppClassLoader extends DexClassLoader {
	private static final String TAG = AppClassLoader.class.getName();

	private static AppClassLoader instance;
	private static ZipFile zipFile;
	private static String dataDir;
	private static File oldResDir;

	private final String dexPath;

	AppClassLoader(String paths, String tmpDir, ClassLoader parent, File appDir) {
		super(paths, tmpDir, null, parent);
		dexPath = paths;
		if (appDir == null)
			throw new NullPointerException("App path is null");
		oldResDir = new File(appDir, Config.MIDLET_RES_DIR);
		instance = this;
		setDataDir(appDir);
		File jar = new File(appDir, Config.MIDLET_RES_FILE);
		zipFile = jar.exists() ? new ZipFile(jar) : null;
	}

	public static void setDataDir(File appDir) {
		dataDir = appDir.getParentFile().getParent() + Config.MIDLET_DATA_DIR + appDir.getName();
	}

	public static InputStream getResourceAsStream(Class<?> resClass, String resName) {
		Log.d(TAG, "CUSTOM GET RES CALLED WITH PATH: " + resName);
		if (resName == null || resName.equals("")) {
			Log.w(TAG, "Can't load res on empty path");
			return null;
		}
		// Add support for Siemens file path
		String normName = resName.replace('\\', '/');
		// Remove double slashes
		normName = normName.replaceAll("//+", "/");
		if (normName.charAt(0) != '/' && resClass != null && resClass.getPackage() != null) {
			String className = resClass.getPackage().getName().replace('.', '/');
			normName = className + "/" + normName;
		}
		// Remove leading slash
		if (normName.charAt(0) == '/') {
			normName = normName.substring(1);
		}
		byte[] data = getResourceBytes(normName);
		if (data == null) {
			Log.w(TAG, "Can't load res: " + resName);
			return null;
		}
		return new ByteArrayInputStream(data);
	}

	public static String getDataDir() {
		return dataDir;
	}

	public static byte[] getResourceAsBytes(String resName) {
		if (resName == null || resName.equals("")) {
			Log.w(TAG, "Can't load res on empty path");
			return null;
		}
		// Add support for Siemens file path
		String normName = resName.replace('\\', '/');
		// Remove double slashes
		normName = normName.replaceAll("//+", "/");
		// Remove leading slash
		if (normName.charAt(0) == '/') {
			normName = normName.substring(1);
		}
		byte[] data = getResourceBytes(normName);
		if (data == null) {
			Log.w(TAG, "Can't load res: " + resName);
			return null;
		}
		return data;
	}

	private static byte[] getResourceBytes(String name) {
		if (name.equals("")) {
			Log.w(TAG, "Can't load res on empty path");
			return null;
		}
		if (!BuildConfig.FULL_EMULATOR) {
			try {
				InputStream stream = AppClassLoader.class.getClassLoader().getResourceAsStream(name);
				if (stream != null) {
					return IOUtils.toByteArray(stream);
				}
				Log.e(TAG, "getResourceBytes: resource not found " + name);
				return null;
			} catch (Exception e) {
				Log.e(TAG, "getResourceBytes: " + name, e);
				return null;
			}
		}
		if (zipFile == null) {
			final File file = new File(oldResDir, name);
			try {
				return FileUtils.getBytes(file);
			} catch (Exception e) {
				Log.w(TAG, "getResourceBytes: from file=" + file, e);
				return null;
			}
		}
		DataInputStream dis = null;
		try {
			FileHeader header = zipFile.getFileHeader(name);
			if (header == null) {
				return null;
			}
			dis = new DataInputStream(zipFile.getInputStream(header));
			byte[] data = new byte[(int) header.getUncompressedSize()];
			dis.readFully(data);
			return data;
		} catch (Exception e) {
			Log.e(TAG, "getResourceBytes: ", e);
		} finally {
			if (dis != null) {
				try {
					dis.close();
				} catch (IOException e) {
					Log.e(TAG, "getResourceBytes: error close stream", e);
				}
			}
		}
		return null;
	}

	/** Names of every class inside the game's dex (read from its class table). */
	public java.util.List<String> classNames() {
		java.util.List<String> out = new java.util.ArrayList<>();
		try (java.io.RandomAccessFile f = new java.io.RandomAccessFile(dexPath, "r")) {
			byte[] all = new byte[(int) f.length()];
			f.readFully(all);
			java.nio.ByteBuffer b = java.nio.ByteBuffer.wrap(all).order(java.nio.ByteOrder.LITTLE_ENDIAN);
			int strOff = b.getInt(0x3C), typeOff = b.getInt(0x44), clsSize = b.getInt(0x60), clsOff = b.getInt(0x64);
			for (int i = 0; i < clsSize; i++) {
				int typeIdx = b.getInt(clsOff + i * 32);
				int strIdx = b.getInt(typeOff + typeIdx * 4);
				int p = b.getInt(strOff + strIdx * 4);
				while ((all[p] & 0x80) != 0) p++; // skip the utf16 length (uleb128)
				p++;
				int e = p;
				while (all[e] != 0) e++;
				String d = new String(all, p, e - p, java.nio.charset.StandardCharsets.UTF_8);
				if (d.length() > 2 && d.charAt(0) == 'L' && d.endsWith(";")) out.add(d.substring(1, d.length() - 1).replace('/', '.'));
			}
		} catch (Throwable t) {
			Log.w(TAG, "classNames", t);
		}
		return out;
	}

	/** The class if the game already loaded it, otherwise null (never loads anything). */
	public Class<?> peek(String name) {
		return findLoadedClass(name);
	}

	public static AppClassLoader getInstance() {
		return instance;
	}

	@Override
	protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
		// First, check if the class is already loaded
		Class<?> loadedClass = findLoadedClass(name);
		if (loadedClass != null) {
			return loadedClass;
		}

		try {
			// Try to load the class from the URLs of this classloader
			Class<?> localClass = findClass(name);
			if (resolve) {
				resolveClass(localClass);
			}
			return localClass;
		} catch (ClassNotFoundException e) {
			// Class not found in this classloader, delegate to parent classloader
			return super.loadClass(name, resolve);
		}
	}
}
