package distantdetails.mixin;

import distantdetails.common.ShaderPatch;
import java.util.Optional;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   targets = {"net.irisshaders.iris.pipeline.IrisRenderingPipeline"},
   remap = false
)
public abstract class IrisPipelineMixin {
   @Inject(
      method = {"getDHGenericShader"},
      at = {@At("RETURN")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void distantdetails$keepTrueSize(CallbackInfoReturnable<Optional<Object>> var1) {
      Optional var2 = (Optional)var1.getReturnValue();
      if (var2 != null && var2.isPresent()) {
         Object var3 = ShaderPatch.patch(var2.get());
         if (var3 != var2.get()) {
            var1.setReturnValue(Optional.of(var3));
         }
      }

   }
}
