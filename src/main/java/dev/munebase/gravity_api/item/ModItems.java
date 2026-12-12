package dev.munebase.gravity_api.item;

import dev.munebase.gravity_api.GravityChangerMod;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public abstract class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(GravityChangerMod.MOD_ID);

    public static final DeferredItem<Item> GRAVITY_CHANGER_DOWN = changer("gravity_changer_down", Direction.DOWN);
    public static final DeferredItem<Item> GRAVITY_CHANGER_UP = changer("gravity_changer_up", Direction.UP);
    public static final DeferredItem<Item> GRAVITY_CHANGER_NORTH = changer("gravity_changer_north", Direction.NORTH);
    public static final DeferredItem<Item> GRAVITY_CHANGER_SOUTH = changer("gravity_changer_south", Direction.SOUTH);
    public static final DeferredItem<Item> GRAVITY_CHANGER_WEST = changer("gravity_changer_west", Direction.WEST);
    public static final DeferredItem<Item> GRAVITY_CHANGER_EAST = changer("gravity_changer_east", Direction.EAST);

    public static final DeferredItem<Item> GRAVITY_CHANGER_DOWN_AOE = changerAoe("gravity_changer_down_aoe", Direction.DOWN);
    public static final DeferredItem<Item> GRAVITY_CHANGER_UP_AOE = changerAoe("gravity_changer_up_aoe", Direction.UP);
    public static final DeferredItem<Item> GRAVITY_CHANGER_NORTH_AOE = changerAoe("gravity_changer_north_aoe", Direction.NORTH);
    public static final DeferredItem<Item> GRAVITY_CHANGER_SOUTH_AOE = changerAoe("gravity_changer_south_aoe", Direction.SOUTH);
    public static final DeferredItem<Item> GRAVITY_CHANGER_WEST_AOE = changerAoe("gravity_changer_west_aoe", Direction.WEST);
    public static final DeferredItem<Item> GRAVITY_CHANGER_EAST_AOE = changerAoe("gravity_changer_east_aoe", Direction.EAST);

    private static DeferredItem<Item> changer(String id, Direction direction) {
        return ITEMS.register(id, () -> new GravityChangerItem(new Item.Properties().stacksTo(1), direction));
    }

    private static DeferredItem<Item> changerAoe(String id, Direction direction) {
        return ITEMS.register(id, () -> new GravityChangerItemAOE(new Item.Properties().stacksTo(1), direction));
    }
}
