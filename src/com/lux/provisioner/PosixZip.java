package com.lux.provisioner;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.CRC32;

/** Minimal zip writer that records Unix file permissions, so unzip restores them (for example an executable script). */
public final class PosixZip {
    private static final class Entry {
        byte[] name;
        byte[] data;
        int mode;
        long crc;
        int offset;
    }

    private final List<Entry> entries = new ArrayList<>();
    private final ByteArrayOutputStream out = new ByteArrayOutputStream();

    /** mode is a Unix mode such as 0100755 (executable file) or 0100644 (plain file). */
    public PosixZip add(String name, byte[] data, int mode) throws IOException {
        Entry e = new Entry();
        e.name = name.getBytes(StandardCharsets.UTF_8);
        e.data = data;
        e.mode = mode;
        CRC32 c = new CRC32();
        c.update(data);
        e.crc = c.getValue();
        e.offset = out.size();
        w32(0x04034b50);
        w16(20); w16(0x0800); w16(0); w16(0); w16(0x21);
        w32(e.crc); w32(data.length); w32(data.length);
        w16(e.name.length); w16(0);
        out.write(e.name);
        out.write(data);
        entries.add(e);
        return this;
    }

    public void writeTo(OutputStream os) throws IOException {
        int start = out.size();
        for (Entry e : entries) {
            w32(0x02014b50);
            w16(0x0314); w16(20); w16(0x0800); w16(0); w16(0); w16(0x21);
            w32(e.crc); w32(e.data.length); w32(e.data.length);
            w16(e.name.length); w16(0); w16(0); w16(0); w16(0);
            w32(((long) e.mode) << 16);
            w32(e.offset);
            out.write(e.name);
        }
        int size = out.size() - start;
        w32(0x06054b50);
        w16(0); w16(0); w16(entries.size()); w16(entries.size());
        w32(size); w32(start); w16(0);
        out.writeTo(os);
    }

    private void w16(int v) {
        out.write(v & 0xff);
        out.write((v >> 8) & 0xff);
    }

    private void w32(long v) {
        w16((int) (v & 0xffff));
        w16((int) ((v >> 16) & 0xffff));
    }
}
