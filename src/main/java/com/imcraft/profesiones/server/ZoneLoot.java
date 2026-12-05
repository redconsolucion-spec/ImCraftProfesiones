package com.imcraft.profesiones.server;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.world.Zones;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.NotNull;

/**
 * Botín según la zona donde está el contenedor (solo nuestras tablas casa/ y edificio/):
 * pueblo = menos y casi sin armas; ciudad = normal; metrópoli = una tirada extra de la misma tabla.
 */
public class ZoneLoot extends LootModifier {

    public static final DeferredRegister<Codec<? extends IGlobalLootModifier>> SERIALIZERS =
            DeferredRegister.create(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, ImcraftProfesiones.MODID);
    public static final RegistryObject<Codec<ZoneLoot>> CODEC = SERIALIZERS.register("zona",
            () -> RecordCodecBuilder.create(inst -> codecStart(inst).apply(inst, ZoneLoot::new)));
    /** 5.19.3: el botín vanilla y la pesca sin encantamientos. */
    public static final RegistryObject<Codec<SinEncantar.Botin>> SIN_ENCANTAR = SERIALIZERS.register("sin_encantar",
            () -> RecordCodecBuilder.create(inst -> codecStart(inst).apply(inst, SinEncantar.Botin::new)));

    public ZoneLoot(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected @NotNull ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext ctx) {
        KitConfig.Ajustes s = KitConfig.settings();
        if (!s.botin_por_zona) return loot;
        ResourceLocation id = ctx.getQueriedLootTableId();
        if (id == null || !id.getNamespace().equals(ImcraftProfesiones.MODID)) return loot;
        if (!id.getPath().startsWith("casa/") && !id.getPath().startsWith("edificio/")) return loot;
        Vec3 o = ctx.getParamOrNull(LootContextParams.ORIGIN);
        if (o == null) return loot;
        Zones.Zone zone = Zones.at(ctx.getLevel(), (int) Math.floor(o.x), (int) Math.floor(o.z));
        switch (zone) {
            case PUEBLO -> loot.removeIf(st -> {
                boolean weapon = isWeapon(st);
                return ctx.getRandom().nextFloat() < (weapon ? s.botin_pueblo_sin_armas : s.botin_pueblo_menos);
            });
            case METROPOLI -> {
                if (ctx.getRandom().nextFloat() < s.botin_metropoli_extra) {
                    LootTable t = ctx.getLevel().getServer().getLootData().getLootTable(id);
                    t.getRandomItemsRaw(ctx, st -> {
                        if (loot.size() < 9) loot.add(st);      // que quepa hasta en los contenedores chicos (9 casillas)
                    });
                }
            }
            default -> { }
        }
        return loot;
    }

    private static boolean isWeapon(ItemStack st) {
        ResourceLocation k = ForgeRegistries.ITEMS.getKey(st.getItem());
        if (k == null) return false;
        String n = k.getNamespace(), p = k.getPath();
        return n.equals("tacz") || p.contains("ammo") || p.contains("municion") || p.contains("pistol") || p.contains("rifle");
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return CODEC.get();
    }
}
