package com.otacon21.boundarymarker.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.otacon21.boundarymarker.Config;
import com.otacon21.boundarymarker.LineData;
import com.otacon21.boundarymarker.LineMath;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.NodeEvaluator;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;

/** Quita de los pasos posibles de un aldeano los que cruzan (o entran en) una línea del lápiz, para que el pathfinding las rodee. */
@Mixin(WalkNodeEvaluator.class)
public abstract class WalkNodeEvaluatorMixin extends NodeEvaluator {
    @Inject(method = "getNeighbors", at = @At("RETURN"), cancellable = true)
    private void boundaryMarker$avoidLines(Node[] out, Node node, CallbackInfoReturnable<Integer> cir) {
        if (this.mob == null || !Config.affects(this.mob) || !(this.mob.level() instanceof ServerLevel level)) return;
        LineData data = LineData.get(level);
        if (data.isEmpty()) return;
        LineMath.Limits lim = LineMath.Limits.fromConfig();
        int count = cir.getReturnValue();
        int kept = 0;
        for (int i = 0; i < count; i++) {
            Node next = out[i];
            if (!LineMath.blocked(data, node.x + 0.5, node.z + 0.5, next.x + 0.5, next.z + 0.5, node.y, lim)) {
                out[kept++] = next;
            }
        }
        cir.setReturnValue(kept);
    }
}
