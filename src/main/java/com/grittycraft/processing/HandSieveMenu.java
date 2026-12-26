package com.grittycraft.processing;

import com.grittycraft.logic.HungerMechanics;
import com.grittycraft.processing.sieve.SieveDrop;
import com.grittycraft.processing.sieve.SieveLoot;
import com.grittycraft.registry.GrittyMenus;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Handheld sieve workbench menu (vanilla-style layout):
 * <ul>
 *   <li>Slot 0 (top center): input item — sifting auto-starts immediately when placed!</li>
 *   <li>Slot 1 (right side): installed sieve mesh synced with the held hand sieve.</li>
 *   <li>Slots 2..10 (single bottom row): 9 output slots collecting rolled sieve drops.</li>
 * </ul>
 * Each item takes {@value #SIFT_TICKS} ticks (10 seconds) to sift. While actively sifting,
 * the screen cannot be closed and input/mesh slots are locked.
 */
public class HandSieveMenu extends AbstractContainerMenu {
    public static final int INPUT_SLOT = 0;
    public static final int MESH_SLOT = 1;
    public static final int OUTPUT_START = 2;
    public static final int OUTPUT_COUNT = 9;
    public static final int SIEVE_SLOT_COUNT = 2 + OUTPUT_COUNT; // 11

    /** 10 seconds per item (20 ticks/s * 10s). */
    public static final int SIFT_TICKS = 200;
    /** 1 full drumstick (2 food points) per manual sift. */
    public static final int SIFT_HUNGER_COST = 2;

    private final Player player;
    private final Level level;
    private final InteractionHand hand;
    private final int lockedHotbarIndex; // -1 if offhand
    private final SimpleContainer container;
    private final ContainerData data;

    private int progress;
    private boolean active;

    public HandSieveMenu(int containerId, Inventory playerInv, boolean mainHand) {
        this(containerId, playerInv, mainHand ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND,
                new SimpleContainer(SIEVE_SLOT_COUNT), new SimpleContainerData(2));
    }

    public HandSieveMenu(int containerId, Inventory playerInv, InteractionHand hand,
                         SimpleContainer container, ContainerData data) {
        super(GrittyMenus.HAND_SIEVE.get(), containerId);
        this.player = playerInv.player;
        this.level = playerInv.player.level();
        this.hand = hand;
        this.lockedHotbarIndex = hand == InteractionHand.MAIN_HAND ? playerInv.selected : -1;
        this.container = container;
        this.data = data;

        // Pre-populate mesh slot from the held hand sieve on server open.
        if (!this.level.isClientSide) {
            ItemStack held = this.player.getItemInHand(this.hand);
            SieveBlock.MeshType mesh = HandSieveData.getMesh(held);
            if (mesh != SieveBlock.MeshType.NONE) {
                this.container.setItem(MESH_SLOT, SieveBlock.meshStack(mesh));
            }
        }

        // Slot 0: Top-center Input slot (players can always take out or add same item; removing pauses sifting)
        this.addSlot(new Slot(this.container, INPUT_SLOT, 80, 18) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                if (!HandSieveMenu.this.isSifting()) {
                    return true;
                }
                ItemStack cur = this.getItem();
                return !cur.isEmpty() && ItemStack.isSameItemSameComponents(cur, stack)
                        && cur.getCount() < cur.getMaxStackSize();
            }

            @Override
            public boolean mayPickup(Player p) {
                return true;
            }
        });

        // Slot 1: Right-side Mesh slot
        this.addSlot(new Slot(this.container, MESH_SLOT, 138, 34) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return !HandSieveMenu.this.isSifting() && SieveBlock.meshTypeFor(stack) != null;
            }

            @Override
            public boolean mayPickup(Player p) {
                return !HandSieveMenu.this.isSifting();
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }

            @Override
            public void setChanged() {
                super.setChanged();
                syncMeshToHeldItem();
            }
        });

        // Slots 2..10: Single horizontal output row (9 slots)
        for (int col = 0; col < OUTPUT_COUNT; col++) {
            this.addSlot(new Slot(this.container, OUTPUT_START + col, 8 + col * 18, 64) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }
            });
        }

        // Player inventory (3x9)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInv, col + row * 9 + 9, 8 + col * 18, 96 + row * 18));
            }
        }
        // Player hotbar (1x9) — lock the held hand sieve slot while open.
        for (int col = 0; col < 9; col++) {
            final boolean isLocked = (col == this.lockedHotbarIndex);
            this.addSlot(new Slot(playerInv, col, 8 + col * 18, 154) {
                @Override
                public boolean mayPickup(Player p) {
                    return !isLocked && super.mayPickup(p);
                }

                @Override
                public boolean mayPlace(ItemStack stack) {
                    return !isLocked && super.mayPlace(stack);
                }
            });
        }

        this.addDataSlots(this.data);
    }

    public boolean isSifting() {
        return this.data.get(1) != 0;
    }

    public int getProgress() {
        return this.data.get(0);
    }

    public SieveBlock.MeshType currentMesh() {
        return SieveBlock.meshTypeFor(this.container.getItem(MESH_SLOT));
    }

    public int getMeshLevel() {
        SieveBlock.MeshType m = currentMesh();
        return m == null ? 0 : m.level();
    }

    private boolean canStartSift() {
        if (!HungerMechanics.hasFood(this.player, SIFT_HUNGER_COST)) {
            return false;
        }
        ItemStack input = this.container.getItem(INPUT_SLOT);
        SieveBlock.MeshType mesh = currentMesh();
        if (input.isEmpty() || mesh == null || mesh == SieveBlock.MeshType.NONE) {
            return false;
        }
        return !SieveLoot.matchingDrops(this.level, mesh, input).isEmpty();
    }

    @Override
    public void broadcastChanges() {
        if (!this.level.isClientSide) {
            if (!this.active) {
                // Auto-start immediately whenever a valid siftable item is in the top input slot.
                if (canStartSift()) {
                    this.active = true;
                    this.progress = 0;
                    syncData();
                }
            } else {
                // Auto-pause immediately if the input item is removed or mesh missing
                if (!canStartSift()) {
                    this.active = false;
                    this.progress = 0;
                    syncData();
                } else {
                    this.progress++;
                    if (this.progress % 20 == 0) {
                        this.level.playSound(null, this.player.blockPosition(), SoundEvents.SAND_STEP,
                                SoundSource.PLAYERS, 0.45F, 0.85F + this.level.random.nextFloat() * 0.25F);
                    }
                    if (this.progress >= SIFT_TICKS) {
                        finishSift();
                    } else {
                        syncData();
                    }
                }
            }
        }
        super.broadcastChanges();
    }

    private void finishSift() {
        this.active = false;
        this.progress = 0;

        ItemStack input = this.container.getItem(INPUT_SLOT);
        SieveBlock.MeshType mesh = currentMesh();
        if (this.level instanceof ServerLevel serverLevel && !input.isEmpty() && mesh != null) {
            List<SieveDrop> drops = SieveLoot.matchingDrops(this.level, mesh, input);
            if (!drops.isEmpty()) {
                List<ItemStack> rolled = SieveLoot.rollDrops(serverLevel, drops);
                for (ItemStack out : rolled) {
                    insertOutput(out);
                }
                input.shrink(1);
                this.container.setItem(INPUT_SLOT, input);
                HungerMechanics.consumeFood(this.player, SIFT_HUNGER_COST);
                if (!this.player.getAbilities().instabuild) {
                    ItemStack sieve = this.player.getItemInHand(this.hand);
                    if (sieve.is(ProcessingCatalog.HAND_SIEVE.get())) {
                        EquipmentSlot eq = this.hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
                        sieve.hurtAndBreak(1, this.player, eq);
                    }
                }
                this.level.playSound(null, this.player.blockPosition(), SoundEvents.SAND_BREAK,
                        SoundSource.PLAYERS, 0.7F, 0.85F + this.level.random.nextFloat() * 0.3F);
            }
        }

        // Continue automatically if more siftable items remain in the top slot.
        if (canStartSift()) {
            this.active = true;
            this.progress = 0;
        }
        syncData();
    }

    private void insertOutput(ItemStack stack) {
        ItemStack remaining = stack.copy();
        for (int i = OUTPUT_START; i < OUTPUT_START + OUTPUT_COUNT && !remaining.isEmpty(); i++) {
            ItemStack cur = this.container.getItem(i);
            if (!cur.isEmpty() && ItemStack.isSameItemSameComponents(cur, remaining)) {
                int space = Math.min(cur.getMaxStackSize() - cur.getCount(), remaining.getCount());
                if (space > 0) {
                    cur.grow(space);
                    remaining.shrink(space);
                    this.container.setItem(i, cur);
                }
            }
        }
        for (int i = OUTPUT_START; i < OUTPUT_START + OUTPUT_COUNT && !remaining.isEmpty(); i++) {
            if (this.container.getItem(i).isEmpty()) {
                int take = Math.min(remaining.getMaxStackSize(), remaining.getCount());
                this.container.setItem(i, remaining.split(take));
            }
        }
        if (!remaining.isEmpty()) {
            if (!this.player.getInventory().add(remaining)) {
                this.player.drop(remaining, false);
            }
        }
    }

    private void syncMeshToHeldItem() {
        if (this.level.isClientSide) {
            return;
        }
        ItemStack held = this.player.getItemInHand(this.hand);
        if (!held.is(ProcessingCatalog.HAND_SIEVE.get())) {
            return;
        }
        SieveBlock.MeshType mesh = SieveBlock.meshTypeFor(this.container.getItem(MESH_SLOT));
        if (mesh == null) {
            HandSieveData.clearMesh(held);
        } else {
            HandSieveData.setMesh(held, mesh);
        }
    }

    private void syncData() {
        this.data.set(0, this.progress);
        this.data.set(1, this.active ? 1 : 0);
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player p) {
        if (isSifting() && slotId == MESH_SLOT) {
            if (!this.level.isClientSide) {
                p.displayClientMessage(Component.literal("§c筛选进行中，无法取下或更换筛网"), true);
            }
            return;
        }
        super.clicked(slotId, button, clickType, p);
    }

    @Override
    public ItemStack quickMoveStack(Player p, int index) {
        if (isSifting() && index == MESH_SLOT) {
            return ItemStack.EMPTY;
        }
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();

        if (index < SIEVE_SLOT_COUNT) {
            if (!this.moveItemStackTo(stack, SIEVE_SLOT_COUNT, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!isSifting() && SieveBlock.meshTypeFor(stack) != null) {
            if (!this.moveItemStackTo(stack, MESH_SLOT, MESH_SLOT + 1, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            if (!this.moveItemStackTo(stack, INPUT_SLOT, INPUT_SLOT + 1, false)) {
                return ItemStack.EMPTY;
            }
        }

        if (stack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }

    @Override
    public void removed(Player p) {
        super.removed(p);
        if (!this.level.isClientSide) {
            syncMeshToHeldItem();
            for (int i = INPUT_SLOT; i < SIEVE_SLOT_COUNT; i++) {
                if (i == MESH_SLOT) continue; // Keep mesh installed inside the hand sieve.
                ItemStack s = this.container.removeItemNoUpdate(i);
                if (!s.isEmpty()) {
                    if (!p.getInventory().add(s)) {
                        p.drop(s, false);
                    }
                }
            }
        }
    }

    @Override
    public boolean stillValid(Player p) {
        return p.getItemInHand(this.hand).is(ProcessingCatalog.HAND_SIEVE.get());
    }
}
