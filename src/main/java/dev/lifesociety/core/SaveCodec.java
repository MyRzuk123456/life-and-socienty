package dev.lifesociety.core;
import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Версионированный бинарный формат; запись через временный файл, чтобы сбой не испортил сохранение. */
public final class SaveCodec {
    private static final int VERSION = 1;

    public static void save(Society s, Path file) throws IOException {
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        try (var out = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(tmp)))) {
            out.writeInt(VERSION);
            out.writeLong(s.day);
            out.writeInt(s.people.size());
            for (Person p : s.people.values()) {
                uuid(out, p.id()); out.writeUTF(p.firstName()); out.writeUTF(p.lastName());
                out.writeUTF(p.sex().name()); out.writeLong(p.birthDay()); out.writeUTF(p.profession());
                out.writeUTF(p.trait().name()); out.writeBoolean(p.player());
                optional(out, p.parentA()); optional(out, p.parentB());
                out.writeInt(p.skinTone()); out.writeInt(p.hairColor());
            }
            out.writeInt(s.bonds.size());
            for (var e : s.bonds.entrySet()) {
                uuid(out, e.getKey().a()); uuid(out, e.getKey().b());
                Bond b = e.getValue();
                out.writeInt(b.points); out.writeUTF(b.stage.name()); out.writeInt(b.lastDone.size());
                for (var d : b.lastDone.entrySet()) { out.writeUTF(d.getKey().name()); out.writeLong(d.getValue()); }
            }
        }
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    public static Society load(Path file, long seed) throws IOException {
        try (var in = new DataInputStream(new BufferedInputStream(Files.newInputStream(file)))) {
            int version = in.readInt();
            if (version != VERSION) throw new IOException("Неизвестная версия сохранения: " + version);
            Society s = new Society(seed);
            s.day = in.readLong();
            for (int n = in.readInt(); n > 0; n--) {
                Person p = new Person(uuid(in), in.readUTF(), in.readUTF(), Sex.valueOf(in.readUTF()), in.readLong(),
                        in.readUTF(), Trait.valueOf(in.readUTF()), in.readBoolean(), optional(in), optional(in),
                        in.readInt(), in.readInt());
                s.people.put(p.id(), p);
            }
            for (int n = in.readInt(); n > 0; n--) {
                Pair key = Pair.of(uuid(in), uuid(in));
                Bond b = new Bond();
                b.points = in.readInt(); b.stage = Stage.valueOf(in.readUTF());
                for (int m = in.readInt(); m > 0; m--) b.lastDone.put(Action.valueOf(in.readUTF()), in.readLong());
                s.bonds.put(key, b);
            }
            return s;
        }
    }

    private static void uuid(DataOutput o, UUID u) throws IOException {
        o.writeLong(u.getMostSignificantBits()); o.writeLong(u.getLeastSignificantBits());
    }
    private static UUID uuid(DataInput i) throws IOException { return new UUID(i.readLong(), i.readLong()); }
    private static void optional(DataOutput o, UUID u) throws IOException {
        o.writeBoolean(u != null);
        if (u != null) uuid(o, u);
    }
    private static UUID optional(DataInput i) throws IOException { return i.readBoolean() ? uuid(i) : null; }
}
