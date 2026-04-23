/*
 * Decompiled with CFR 0.152.
 */
package com.turtlehoarder.cobblemonchallenge.common.mixins.battles;

import com.turtlehoarder.cobblemonchallenge.common.util.ChallengeUtil;
import java.util.UUID;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Pseudo
@Mixin(targets={"com/cobblemon/mod/common/battles/interpreter/instructions/SwitchInstruction$Companion$createEntitySwitch$1"}, remap=false)
public abstract class SecondCallerMixin {
    @ModifyArgs(method={"invoke(Ljava/lang/Object;)V"}, at=@At(value="INVOKE", target="com/cobblemon/mod/common/pokemon/Pokemon.sendOutWithAnimation$default (Lcom/cobblemon/mod/common/pokemon/Pokemon;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/phys/Vec3;Ljava/util/UUID;ZLcom/cobblemon/mod/common/entity/pokemon/effects/IllusionEffect;Lkotlin/jvm/functions/Function1;ILjava/lang/Object;)Ljava/util/concurrent/CompletableFuture;"), remap=false)
    private void modifySecondArgs(Args args) {
        LivingEntity source = (LivingEntity)args.get(1);
        UUID battleId = (UUID)args.get(4);
        Vec3d oldPosition = (Vec3d)args.get(3);
        Vec3d newPosition = source.getPos();
        if (battleId != null) {
            double distanceToThrow = source.getPos().distanceTo(oldPosition);
            if (ChallengeUtil.isBattleChallenge(battleId) && distanceToThrow > 50.0) {
                args.set(3, newPosition);
            }
        }
    }
}
