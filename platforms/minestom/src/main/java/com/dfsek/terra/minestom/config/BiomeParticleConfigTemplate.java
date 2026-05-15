package com.dfsek.terra.minestom.config;

import com.dfsek.tectonic.api.config.template.annotations.Default;
import com.dfsek.tectonic.api.config.template.annotations.Value;
import com.dfsek.tectonic.api.config.template.object.ObjectTemplate;
import net.kyori.adventure.nbt.CompoundBinaryTag;
import net.minestom.server.adventure.MinestomAdventure;
import net.minestom.server.codec.Transcoder;
import net.minestom.server.particle.Particle;
import net.minestom.server.world.attribute.AmbientParticle;
import org.slf4j.LoggerFactory;

import java.io.IOException;


public class BiomeParticleConfigTemplate implements ObjectTemplate<AmbientParticle> {
    @Value("particle")
    @Default
    private String particle = null;

    @Value("probability")
    @Default
    private Float probability = null;

    @Override
    public AmbientParticle get() {
        if(particle == null || probability == null) {
            return null;
        }

        String[] parts = particle.split("\\{");
        Particle parsedParticle = Particle.fromKey(parts[0]);
        if(parts.length > 1) {
            int start = particle.indexOf("{");
            String dataString = particle.substring(start);
            CompoundBinaryTag nbt = null;
            try {
                nbt = MinestomAdventure.NBT_CODEC.decode(dataString);
                // transform minecraft:x{a=b} into {type=minecraft:x, a=b} as described in Particle.CODEC
                nbt = nbt.putString("type", parts[0]);
                if(nbt.contains("block_state")) {
                    // extract block state into a string per Block.STATE_CODEC
                    CompoundBinaryTag state = nbt.getCompound("block_state");
                    nbt = nbt.remove("block_state");
                    nbt = nbt.putString("block_state",
                        state.getString("Name") +
                        // untested properties handling
                        (state.contains("Properties") ? MinestomAdventure.NBT_CODEC.encode(state.getCompound("Properties")) : ""));
                }
                parsedParticle = Particle.CODEC.decode(Transcoder.NBT, nbt).orElseThrow();
            } catch(Exception e) {
                String nbtString = "null";
                try {
                    nbtString = (nbt == null ? "null" : MinestomAdventure.NBT_CODEC.encode(nbt));
                } catch(IOException _) { }
                LoggerFactory.getLogger(BiomeParticleConfigTemplate.class).warn("Failed to decode particle from '" + particle + "', nbt: '" + nbtString + "'", e);
                // don't return here, use the default Particle data parameters as fallback when parsing particle fails
            }
        }

        return new AmbientParticle(
            parsedParticle,
            probability
        );
    }
}
