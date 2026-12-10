package net.ccbluex.liquidbounce.ultralight.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.platform.SDLEventHandler;
import net.ccbluex.liquidbounce.integration.backend.BrowserBackendManager;
import net.ccbluex.liquidbounce.ultralight.backend.UltralightBrowserBackend;
import net.minecraft.client.Minecraft;
import org.jspecify.annotations.NullMarked;
import org.lwjgl.sdl.SDLEvents;
import org.lwjgl.sdl.SDL_Event;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

@NullMarked
@Mixin(SDLEventHandler.class)
public abstract class MixinSDLEventHandler {

    @Shadow
    @Final
    private Minecraft minecraft;

    @Unique
    private final List<String> droppedFiles = new ArrayList<>();

    @Inject(method = "pollEvents", at = @At(value = "INVOKE", target = "Lorg/lwjgl/sdl/SDL_Event;type()I"))
    private void hookFileDrop(CallbackInfo ci, @Local SDL_Event event) {
        switch (event.type()) {
            case SDLEvents.SDL_EVENT_DROP_BEGIN -> droppedFiles.clear();
            case SDLEvents.SDL_EVENT_DROP_FILE -> {
                var path = event.drop().dataString();
                if (path != null) {
                    droppedFiles.add(path);
                }
            }
            case SDLEvents.SDL_EVENT_DROP_COMPLETE -> {
                var paths = List.copyOf(droppedFiles);
                droppedFiles.clear();
                if (paths.isEmpty()) {
                    return;
                }

                var x = event.drop().x();
                var y = event.drop().y();
                minecraft.execute(() -> {
                    if (BrowserBackendManager.INSTANCE.getBackend() instanceof UltralightBrowserBackend backend) {
                        backend.dropFiles(paths, x, y);
                    }
                });
            }
            default -> {
            }
        }
    }

}
