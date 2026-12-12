package dev.munebase.gravity_api.util;

import dev.munebase.gravity_api.GravityChangerMod;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.attachment.IAttachmentSerializer;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

/** NeoForge data attachments holding gravity state (replace the Fabric build's Cardinal Components). */
public final class GravityAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, GravityChangerMod.MOD_ID);

    // Not copyOnDeath: whether a respawned player keeps gravity depends on config, see GravityChangerMod#onPlayerClone
    public static final Supplier<AttachmentType<GravityDirectionComponent>> GRAVITY = ATTACHMENT_TYPES.register("gravity_direction",
            () -> AttachmentType.builder(holder -> new GravityDirectionComponent((Entity) holder))
                    .serialize(new IAttachmentSerializer<CompoundTag, GravityDirectionComponent>() {
                        @Override
                        public GravityDirectionComponent read(IAttachmentHolder holder, CompoundTag tag, HolderLookup.Provider provider) {
                            GravityDirectionComponent component = new GravityDirectionComponent((Entity) holder);
                            component.readFromNbt(tag, provider);
                            return component;
                        }

                        @Override
                        public CompoundTag write(GravityDirectionComponent component, HolderLookup.Provider provider) {
                            CompoundTag tag = new CompoundTag();
                            component.writeToNbt(tag, provider);
                            return tag;
                        }
                    })
                    .build());

    public static final Supplier<AttachmentType<GravityDimensionStrengthComponent>> DIMENSION_STRENGTH = ATTACHMENT_TYPES.register("gravity_dimension_strength",
            () -> AttachmentType.builder(holder -> new GravityDimensionStrengthComponent((Level) holder))
                    .serialize(new IAttachmentSerializer<CompoundTag, GravityDimensionStrengthComponent>() {
                        @Override
                        public GravityDimensionStrengthComponent read(IAttachmentHolder holder, CompoundTag tag, HolderLookup.Provider provider) {
                            GravityDimensionStrengthComponent component = new GravityDimensionStrengthComponent((Level) holder);
                            component.readFromNbt(tag, provider);
                            return component;
                        }

                        @Override
                        public CompoundTag write(GravityDimensionStrengthComponent component, HolderLookup.Provider provider) {
                            CompoundTag tag = new CompoundTag();
                            component.writeToNbt(tag, provider);
                            return tag;
                        }
                    })
                    .build());

    private GravityAttachments() {}
}
