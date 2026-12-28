package cz.dejvax.roadbuilder.test;

import net.fabricmc.fabric.impl.client.gametest.FabricClientGameTestRunner;
import net.fabricmc.fabric.impl.client.gametest.threading.ThreadingImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fabric 6.0.17 publishes testThread before it registers with PHASER. On a busy machine the
 * client can enter its semaphore first and deadlock startup. Wait for registration only;
 * all normal tick synchronization and test assertions are retained. Test source set only. */
@Mixin(value=FabricClientGameTestRunner.class,remap=false)
public abstract class TestStartupBarrierMixin {
    @Inject(method="start",at=@At("RETURN"))
    private static void roadbuilder$awaitTestRegistration(CallbackInfo ci){
        long deadline=System.nanoTime()+5_000_000_000L;
        while(ThreadingImpl.testThread!=null&&ThreadingImpl.PHASER.getRegisteredParties()<2){
            if(System.nanoTime()>deadline)throw new AssertionError("Fabric test thread did not register within 5 seconds");
            try{Thread.sleep(1);}catch(InterruptedException e){Thread.currentThread().interrupt();throw new AssertionError(e);}
        }
    }
}
