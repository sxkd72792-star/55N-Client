package dev.n55.client.mixin;

import dev.n55.client.module.EspModule;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityMixin {
    @Inject(method = "isGlowing", at = @At("HEAD"), cancellable = true)
    private void n55client$espGlow(CallbackInfoReturnable<Boolean> cir) {
        if (EspModule.shouldGlow((Entity) (Object) this)) cir.setReturnValue(true);
    }
}
