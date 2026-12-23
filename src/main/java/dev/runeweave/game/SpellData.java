package dev.runeweave.game;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.List;

/** Заклинание вместе с расположением рун на страницах холста. */
public record SpellData(List<String> program, List<String> layout) {
    public static final SpellData EMPTY = new SpellData(List.of(), List.of());

    public static final Codec<SpellData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.listOf().fieldOf("program").forGetter(SpellData::program),
            Codec.STRING.listOf().optionalFieldOf("layout", List.of()).forGetter(SpellData::layout)
    ).apply(i, SpellData::new));

    public static final StreamCodec<ByteBuf, SpellData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), SpellData::program,
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), SpellData::layout,
            SpellData::new);
}
