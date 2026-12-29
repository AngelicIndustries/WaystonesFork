package net.blay09.mods.waystones.network.message;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import io.netty.buffer.ByteBuf;

// Only the owner's valid markers for this dimension. Never send inventory contents.
public class MessageStoredCompasses implements IMessage {

    public static final class Target {

        public final int inventories;
        public final long position;
        public final String name;
        public final String customName;

        public Target(int inventories, long position, String name, String customName) {
            this.inventories = inventories;
            this.position = position;
            this.name = name;
            this.customName = customName;
        }

        @Override
        public boolean equals(Object obj) {
            return obj instanceof Target other && inventories == other.inventories
                && position == other.position
                && name.equals(other.name)
                && customName.equals(other.customName);
        }

        @Override
        public int hashCode() {
            return Objects.hash(inventories, position, name, customName);
        }
    }

    public int dimension;
    public final List<Target> targets = new ArrayList<>();

    @Override
    public void fromBytes(ByteBuf buf) {
        dimension = buf.readInt();
        int count = buf.readUnsignedShort();
        for (int i = 0; i < count; i++) {
            targets.add(
                new Target(
                    buf.readUnsignedShort(),
                    buf.readLong(),
                    ByteBufUtils.readUTF8String(buf),
                    ByteBufUtils.readUTF8String(buf)));
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(dimension);
        buf.writeShort(targets.size());
        for (Target target : targets) {
            buf.writeShort(target.inventories);
            buf.writeLong(target.position);
            ByteBufUtils.writeUTF8String(buf, target.name);
            ByteBufUtils.writeUTF8String(buf, target.customName);
        }
    }
}
