/*
 * Decompiled with CFR 0.152.
 */
package com.turtlehoarder.cobblemonchallenge.common.mixins.battles;

import com.cobblemon.mod.common.battles.interpreter.instructions.SwitchInstruction;
import com.turtlehoarder.cobblemonchallenge.common.util.ChallengeUtil;
import java.util.UUID;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(value={SwitchInstruction.class})
public class CallerMixin {
    @ModifyArgs(method={"invoke$lambda$0$1(Lcom/cobblemon/mod/common/battles/pokemon/BattlePokemon;Lnet/minecraft/class_1309;Lcom/cobblemon/mod/common/api/battles/model/PokemonBattle;Lnet/minecraft/class_243;Lcom/cobblemon/mod/common/battles/pokemon/BattlePokemon;Lcom/cobblemon/mod/common/api/battles/model/actor/BattleActor;)Lkotlin/Unit;"}, at=@At(value="INVOKE", target="Lcom/cobblemon/mod/common/pokemon/Pokemon;sendOutWithAnimation$default(Lcom/cobblemon/mod/common/pokemon/Pokemon;Lnet/minecraft/class_1309;Lnet/minecraft/class_3218;Lnet/minecraft/class_243;Ljava/util/UUID;ZLcom/cobblemon/mod/common/entity/pokemon/effects/IllusionEffect;Lkotlin/jvm/functions/Function1;ILjava/lang/Object;)Ljava/util/concurrent/CompletableFuture;"), remap=false)
    private static void modifySendOutPosition(Args args) {
        LivingEntity source = (LivingEntity)args.get(1);
        Vec3d newPosition = source.getPos();
        Vec3d oldPosition = (Vec3d)args.get(3);
        UUID battleId = (UUID)args.get(4);
        if (battleId != null) {
            double distanceToThrow = source.getPos().distanceTo(oldPosition);
            if (ChallengeUtil.isBattleChallenge(battleId) && distanceToThrow > 50.0) {
                args.set(3, newPosition);
            }
        }
    }
}
