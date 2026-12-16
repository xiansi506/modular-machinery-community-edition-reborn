package com.reborn.modularmachinery.block;

import com.reborn.modularmachinery.machine.ReloadCycle;
import java.util.List;
import com.reborn.modularmachinery.authoring.RecipeDocument;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.packs.resources.*;
import net.minecraft.util.Unit;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("modular_machinery_reborn")
@PrefixGameTestTemplate(false)
public final class ReviewReloadTest {
    private static final PreparableReloadListener LISTENER = (barrier, manager, p, f, prep, apply) -> {
        throw new IllegalStateException("review-listener");
    };
    private static final class InterruptedReload extends SimpleReloadInstance<Void> {
        InterruptedReload(ResourceManager manager) {
            super(Runnable::run, Runnable::run, manager, List.of(LISTENER), (b,r,l,p,a) -> {
                throw new IllegalArgumentException("review-state-factory");
            }, CompletableFuture.completedFuture(Unit.INSTANCE));
        }
    }
    @GameTest(template="lightning_fixture",timeoutTicks=60)
    public static void checkReloadBoundary(GameTestHelper t) {
        int initial = ReloadCycle.activeCycles();
        ResourceManager manager = ResourceManager.Empty.INSTANCE;
        for(int i=0;i<2;i++){
            var reload=SimpleReloadInstance.create(manager,List.of(LISTENER),Runnable::run,Runnable::run,CompletableFuture.completedFuture(Unit.INSTANCE),false);
            t.assertTrue(reload.done().isCompletedExceptionally(),"expected listener failure");
            t.assertTrue(ReloadCycle.activeCycles()==initial,"listener failure should clear the session");
        }
        System.out.println("REVIEW listener failed twice; active delta="+(ReloadCycle.activeCycles()-initial));
        boolean interrupted=false;
        try { new InterruptedReload(manager); }
        catch(IllegalArgumentException e) {interrupted="review-state-factory".equals(e.getMessage());}
        t.assertTrue(interrupted,"factory not called");
        int delta=ReloadCycle.activeCycles()-initial;
        System.out.println("REVIEW throwing StateFactory; active delta="+delta);
        t.assertTrue(delta==0,"retained failed constructor");
        var retry=SimpleReloadInstance.create(manager,List.of(LISTENER),Runnable::run,Runnable::run,CompletableFuture.completedFuture(Unit.INSTANCE),false);
        t.assertTrue(retry.done().isCompletedExceptionally() && ReloadCycle.activeCycles()==initial,"retry failed to clean up");
        t.succeed();
    }

    @GameTest(template="lightning_fixture",timeoutTicks=60)
    public static void checkEditor(GameTestHelper t) {
        for (String field : List.of("io-type","item")) {
            var root=RecipeDocument.read("{'type':'modular_machinery_reborn:machine','requirements':[{'type':'item','io-type':'output','item':'minecraft:stone'}]}");
            root.getAsJsonArray("requirements").get(0).getAsJsonObject().remove(field);
            try {
                RecipeDocument.validate(null,root);
                throw new AssertionError("missing field accepted");
            } catch(IllegalArgumentException e) {
                t.assertTrue(e.getMessage().contains("requirements[0]."+field),"missing field path");
            }
        }
        for(String tier:List.of("high_voltage","extreme_high_voltage")){
            var req=RecipeDocument.requirement("lightning");
            com.reborn.modularmachinery.authoring.RecipeQuickEdit.adjust(req,-1);
            t.assertTrue(req.get("amount").getAsLong()==1,"lightning minimum");
            req.addProperty("amount",2147483648L);
            com.reborn.modularmachinery.authoring.RecipeQuickEdit.adjust(req,1);
            t.assertTrue(req.get("amount").getAsLong()==2147483649L,"long lightning amount");
            req.addProperty("amount",1);
            req.addProperty("tier",tier);
            RecipeDocument.perTick(req,true);
            var root=RecipeDocument.read("{'recipeTime':40,'requirements':[]}");
            root.getAsJsonArray("requirements").add(req);
            String summary=RecipeDocument.summary(root).toString();
            t.assertTrue(summary.contains(tier)&&summary.contains("base total 40"),summary);
        }
        t.succeed();
    }
}
