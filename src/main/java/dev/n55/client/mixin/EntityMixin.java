package dev.n55.client.mixin;

import dev.n55.client.module.Modules;
import net.minecraft.entity.Entity;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityMixin {
    @Inject(method = "isGlowing", at = @At("HEAD"), cancellable = true)
    private void n55client$espGlow(CallbackInfoReturnable<Boolean> cir) {
        if (Modules.Esp.shouldGlow((Entity) (Object) this)) cir.setReturnValue(true);
    }

    @Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true)
    private void n55client$nametag(CallbackInfoReturnable<Text> cir) {
        Text t = Modules.Nametags.decorate((Entity) (Object) this, cir.getReturnValue());
        if (t != null) cir.setReturnValue(t);
    }
}
