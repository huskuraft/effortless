package dev.huskuraft.effortless.building.history;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.EmptyStackException;
import java.util.List;

import org.junit.jupiter.api.Test;

import dev.huskuraft.effortless.building.Context;
import dev.huskuraft.effortless.building.operation.ItemSummary;
import dev.huskuraft.effortless.building.operation.Operation;
import dev.huskuraft.effortless.building.operation.OperationResult;
import dev.huskuraft.effortless.building.pattern.MirrorContext;
import dev.huskuraft.effortless.building.pattern.MoveContext;
import dev.huskuraft.effortless.building.pattern.RefactorContext;
import dev.huskuraft.effortless.building.pattern.RotateContext;
import dev.huskuraft.universal.api.core.ItemStack;

class OperationResultStackTest {

    /** A world reduced to a log of applied steps: "+a" adds a, "-a" takes it back. */
    private final List<String> world = new ArrayList<>();

    private record Step(List<String> world, String name, boolean forward) implements Operation {

        @Override
        public Context getContext() {
            return null;
        }

        @Override
        public OperationResult commit() {
            world.add((forward ? "+" : "-") + name);
            var self = this;
            return new OperationResult() {
                @Override
                public Operation getOperation() {
                    return self;
                }

                @Override
                public Operation getReverseOperation() {
                    return new Step(world, name, !forward);
                }

                @Override
                public int getAffectedBlockCount() {
                    return 1;
                }

                @Override
                public List<ItemStack> getItemSummary(ItemSummary itemSummary) {
                    return List.of();
                }
            };
        }

        @Override
        public Operation mirror(MirrorContext mirrorContext) {
            return this;
        }

        @Override
        public Operation move(MoveContext moveContext) {
            return this;
        }

        @Override
        public Operation rotate(RotateContext rotateContext) {
            return this;
        }

        @Override
        public Operation refactor(RefactorContext source) {
            return this;
        }
    }

    private OperationResult apply(String name) {
        return new Step(world, name, true).commit();
    }

    @Test
    void undoAndRedoAreLastInFirstOut() {
        var stack = new OperationResultStack();
        stack.push(apply("a"));
        stack.push(apply("b"));
        assertEquals(2, stack.undoSize());

        stack.undo();
        stack.undo();
        assertEquals(List.of("+a", "+b", "-b", "-a"), world);
        assertEquals(0, stack.undoSize());
        assertEquals(2, stack.redoSize());

        stack.redo();
        assertEquals(List.of("+a", "+b", "-b", "-a", "+a"), world);
        assertEquals(1, stack.undoSize());
        assertEquals(1, stack.redoSize());
    }

    @Test
    void undoAfterRedoTakesTheRedoneStepBack() {
        var stack = new OperationResultStack();
        stack.push(apply("a"));
        stack.undo();
        stack.redo();
        stack.undo();
        assertEquals(List.of("+a", "-a", "+a", "-a"), world);
    }

    @Test
    void aNewStepDropsTheRedoHistory() {
        var stack = new OperationResultStack();
        stack.push(apply("a"));
        stack.undo();
        assertEquals(1, stack.redoSize());
        stack.push(apply("b"));
        assertEquals(0, stack.redoSize());
        assertEquals(1, stack.undoSize());
    }

    /** Callers check undoSize/redoSize first; an empty stack throws rather than doing nothing. */
    @Test
    void emptyStacksThrow() {
        var stack = new OperationResultStack();
        assertThrows(EmptyStackException.class, stack::undo);
        assertThrows(EmptyStackException.class, stack::redo);
    }

}
