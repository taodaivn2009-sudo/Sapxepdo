package btw.community.btwipn.inventory;

import btw.community.btwipn.config.SortMode;
import btw.community.btwipn.queue.ClickAction;
import net.minecraft.src.ItemStack;
import net.minecraft.src.Slot;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Two-phase deterministic planner that:
 * 1. Consolidates partial stacks strictly obeying BTW's ItemStack.getMaxStackSize() and NBT equality.
 * 2. Sorts slots via cycle permutation using the mouse cursor as temporary storage,
 *    working safely even when the inventory/container is 100% full (0 empty slots).
 */
public final class InventorySortPlanner {

    private InventorySortPlanner() {
    }

    public static List<ClickAction> planSort(List<Slot> sortableSlots, SortMode sortMode) {
        if (sortableSlots == null || sortableSlots.size() <= 1) {
            return Collections.emptyList();
        }

        int n = sortableSlots.size();
        ItemStack[] sim = new ItemStack[n];
        for (int i = 0; i < n; i++) {
            sim[i] = ItemStackHelper.copyOrNull(sortableSlots.get(i).getStack());
        }

        SimulationState state = new SimulationState(sortableSlots, sim);

        // Phase 1: Merge partial stacks (fills earlier slots by pulling from later slots)
        for (int target = 0; target < n; target++) {
            ItemStack targetStack = state.sim[target];
            if (targetStack == null || !targetStack.isStackable()) {
                continue;
            }
            int maxTarget = ItemStackHelper.getEffectiveMaxStackSize(targetStack, sortableSlots.get(target));
            if (targetStack.stackSize >= maxTarget) {
                continue;
            }

            for (int src = n - 1; src > target; src--) {
                ItemStack srcStack = state.sim[src];
                if (srcStack == null) {
                    continue;
                }
                if (!ItemStackHelper.canMerge(state.sim[target], srcStack)) {
                    continue;
                }
                int maxSrc = ItemStackHelper.getEffectiveMaxStackSize(srcStack, sortableSlots.get(src));
                if (srcStack.stackSize >= maxSrc) {
                    // Already full stack; no need to split it to fill target
                    continue;
                }

                // Pick up src -> merge into target -> return leftover (if any) back to empty src
                if (!state.leftClick(src)) {
                    return Collections.emptyList();
                }
                if (!state.leftClick(target)) {
                    return Collections.emptyList();
                }
                if (state.cursor != null) {
                    if (!state.leftClick(src)) {
                        return Collections.emptyList();
                    }
                }

                if (state.cursor != null) {
                    return Collections.emptyList();
                }

                if (state.sim[target] == null || state.sim[target].stackSize >= maxTarget) {
                    break;
                }
            }
        }

        // Compute desired target order after consolidation
        ItemStack[] goal = new ItemStack[n];
        for (int i = 0; i < n; i++) {
            goal[i] = ItemStackHelper.copyOrNull(state.sim[i]);
        }
        Arrays.sort(goal, (a, b) -> ItemStackHelper.compare(a, b, sortMode));

        // Phase 2: Cycle-based permutation sort (safe even with 0 empty slots)
        int maxIterations = n * 4 + 16;
        int iterations = 0;

        while (!isSolved(state.sim, goal)) {
            if (++iterations > maxIterations) {
                return Collections.emptyList();
            }

            // Step 2a: Direct move into an empty slot whenever possible (2 clicks, frees source)
            boolean movedIntoEmpty = false;
            for (int target = 0; target < n; target++) {
                if (state.sim[target] == null && goal[target] != null) {
                    int src = findUnsatisfiedMatchingSource(state.sim, goal, goal[target]);
                    if (src != -1) {
                        if (!state.leftClick(src) || !state.leftClick(target)) {
                            return Collections.emptyList();
                        }
                        movedIntoEmpty = true;
                        break;
                    }
                }
            }
            if (movedIntoEmpty) {
                continue;
            }

            // Step 2b: Build bijection among remaining unsatisfied slots and execute one cycle
            int[] nextIdx = buildPermutation(state.sim, goal);
            if (nextIdx == null) {
                return Collections.emptyList();
            }

            int start = chooseCycleStart(state.sim, sortableSlots, nextIdx);
            if (start == -1) {
                break;
            }

            // Pick up start slot -> start becomes temporarily empty (null)
            if (!state.leftClick(start)) {
                return Collections.emptyList();
            }

            int curr = nextIdx[start];
            int guard = 0;
            while (curr != start) {
                if (++guard > n + 2) {
                    return Collections.emptyList();
                }
                if (wouldFailSwapBecauseFullIdentical(state.sim[curr], state.cursor, sortableSlots.get(curr))) {
                    // Safely park cursor in empty `start` slot; at least one item has already
                    // reached its final goal slot so remaining unsatisfied count strictly decreased.
                    if (!state.leftClick(start)) {
                        return Collections.emptyList();
                    }
                    break;
                }
                if (!state.leftClick(curr)) {
                    return Collections.emptyList();
                }
                curr = nextIdx[curr];
            }

            // Place final item on cursor cleanly back into the empty `start` slot
            if (state.cursor != null) {
                if (!state.leftClick(start)) {
                    return Collections.emptyList();
                }
            }

            if (state.cursor != null) {
                return Collections.emptyList();
            }
        }

        // Final integrity check: cursor must be empty and result must match goal
        if (state.cursor != null || !isSolved(state.sim, goal)) {
            return Collections.emptyList();
        }

        return state.actions;
    }

    private static boolean isSolved(ItemStack[] sim, ItemStack[] goal) {
        for (int i = 0; i < sim.length; i++) {
            if (!ItemStackHelper.isExactSameStack(sim[i], goal[i])) {
                return false;
            }
        }
        return true;
    }

    private static int findUnsatisfiedMatchingSource(ItemStack[] sim, ItemStack[] goal, ItemStack needed) {
        for (int i = 0; i < sim.length; i++) {
            if (sim[i] != null
                    && !ItemStackHelper.isExactSameStack(sim[i], goal[i])
                    && ItemStackHelper.isExactSameStack(sim[i], needed)) {
                return i;
            }
        }
        return -1;
    }

    private static int[] buildPermutation(ItemStack[] sim, ItemStack[] goal) {
        int n = sim.length;
        int[] perm = new int[n];
        boolean[] goalClaimed = new boolean[n];
        Arrays.fill(perm, -1);

        // Lock fixed points first
        for (int i = 0; i < n; i++) {
            if (ItemStackHelper.isExactSameStack(sim[i], goal[i])) {
                perm[i] = i;
                goalClaimed[i] = true;
            }
        }

        // Match remaining items to unclaimed goal slots
        for (int i = 0; i < n; i++) {
            if (perm[i] != -1) {
                continue;
            }
            boolean matched = false;
            for (int j = 0; j < n; j++) {
                if (!goalClaimed[j] && ItemStackHelper.isExactSameStack(sim[i], goal[j])) {
                    perm[i] = j;
                    goalClaimed[j] = true;
                    matched = true;
                    break;
                }
            }
            if (!matched) {
                return null;
            }
        }
        return perm;
    }

    /**
     * Picks the safest starting slot for a permutation cycle:
     * prefers any full stack that has an incoming partial stack of the same item type,
     * so the full stack is picked up first (leaving its slot empty when the partial stack arrives).
     */
    private static int chooseCycleStart(ItemStack[] sim, List<Slot> slots, int[] perm) {
        int n = sim.length;
        for (int i = 0; i < n; i++) {
            if (perm[i] == i || sim[i] == null) {
                continue;
            }
            int dest = perm[i];
            if (sim[dest] != null && wouldFailSwapBecauseFullIdentical(sim[dest], sim[i], slots.get(dest))) {
                return dest;
            }
        }
        for (int i = 0; i < n; i++) {
            if (perm[i] != i && sim[i] != null) {
                return i;
            }
        }
        return -1;
    }

    private static boolean wouldFailSwapBecauseFullIdentical(ItemStack slotStack, ItemStack cursorStack, Slot slot) {
        if (slotStack == null || cursorStack == null) {
            return false;
        }
        if (!ItemStackHelper.canMerge(slotStack, cursorStack)) {
            return false;
        }
        int max = ItemStackHelper.getEffectiveMaxStackSize(slotStack, slot);
        return slotStack.stackSize >= max;
    }

    /**
     * Exact virtual simulator for MC 1.6.4 Container.slotClick(slotNumber, button=0, mode=0).
     */
    private static final class SimulationState {
        final List<Slot> slots;
        final ItemStack[] sim;
        ItemStack cursor;
        final List<ClickAction> actions = new ArrayList<>();

        SimulationState(List<Slot> slots, ItemStack[] sim) {
            this.slots = slots;
            this.sim = sim;
            this.cursor = null;
        }

        boolean leftClick(int index) {
            Slot slot = slots.get(index);
            ItemStack slotStack = sim[index];

            // Record click with exact pre-click verification snapshots
            actions.add(new ClickAction(
                    slot.slotNumber,
                    0,
                    ClickAction.MODE_NORMAL,
                    true,
                    slotStack,
                    true,
                    cursor
            ));

            if (slotStack == null && cursor == null) {
                return true;
            }

            if (cursor == null) {
                // Pick up stack from slot
                cursor = slotStack;
                sim[index] = null;
                return true;
            }

            if (slotStack == null) {
                // Place stack into empty slot
                if (!slot.isItemValid(cursor)) {
                    return false;
                }
                int maxPlace = ItemStackHelper.getEffectiveMaxStackSize(cursor, slot);
                if (cursor.stackSize <= maxPlace) {
                    sim[index] = cursor;
                    cursor = null;
                } else {
                    ItemStack placed = cursor.copy();
                    placed.stackSize = maxPlace;
                    sim[index] = placed;
                    cursor.stackSize -= maxPlace;
                }
                return true;
            }

            // Both slotStack and cursor are non-null
            if (ItemStackHelper.canMerge(slotStack, cursor)) {
                int max = ItemStackHelper.getEffectiveMaxStackSize(slotStack, slot);
                int space = max - slotStack.stackSize;
                if (space > 0) {
                    int move = Math.min(space, cursor.stackSize);
                    slotStack.stackSize += move;
                    cursor.stackSize -= move;
                    if (cursor.stackSize <= 0) {
                        cursor = null;
                    }
                }
                // Note: if space == 0, MC 1.6.4 performs a no-op
                return true;
            }

            // Different item types (or non-stackable) -> swap cursor and slotStack
            if (!slot.isItemValid(cursor)) {
                return false;
            }
            int maxSlotLimit = ItemStackHelper.getEffectiveMaxStackSize(cursor, slot);
            if (cursor.stackSize > maxSlotLimit) {
                return false;
            }
            sim[index] = cursor;
            cursor = slotStack;
            return true;
        }
    }
}
