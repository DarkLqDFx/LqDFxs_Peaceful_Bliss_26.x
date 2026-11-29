package work.lqdfxnet.lqdfxspeacefulbliss;

import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.util.thread.SidedThreadGroups;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;
import work.lqdfxnet.lqdfxspeacefulbliss.event.*;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;

@Mod(LqDFxsPeacefulBliss.MODID)
public class LqDFxsPeacefulBliss {
    // Define mod id in a common place for everything to reference
    public static final String MODID = "lqdfxspeacefulbliss";

    // Directly reference a slf4j logger
    public static final Logger LOGGER = LogUtils.getLogger();

    // Tick scheduler queue
    //private static final Collection<Tuple<Runnable, Integer>> workQueue = new ConcurrentLinkedQueue<>();

    // Create a Deferred Registers
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public LqDFxsPeacefulBliss(IEventBus modEventBus, ModContainer modContainer) {

        modEventBus.addListener(this::commonSetup);
        NeoForge.EVENT_BUS.register(this);
        NeoForge.EVENT_BUS.register(DamageEvent.class);
        NeoForge.EVENT_BUS.register(ChangeTargetEvent.class);
        NeoForge.EVENT_BUS.register(MobEvents.class);

        // Register deferred registries
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        CREATIVE_MODE_TABS.register(modEventBus);


        // Register config
        modContainer.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modContainer.registerConfig(ModConfig.Type.SYNCED, Config.SPEC);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        // Some common setup code

    }

    // You can use SubscribeEvent and let the Event Bus discover methods to call
    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        // Do something when the server starts
    }

    // Tick Scheduler
    private static final class ScheduledWork {
        private final Runnable action;
        private int ticksLeft;

        private ScheduledWork(Runnable action, int ticksLeft) {
            this.action = action;
            this.ticksLeft = ticksLeft;
        }
    }

    private static final Collection<ScheduledWork> workQueue = new ConcurrentLinkedQueue<>();

    public static void queueServerWork(int ticks, Runnable action) {
        if (Thread.currentThread().getThreadGroup() == SidedThreadGroups.SERVER) {
            workQueue.add(new ScheduledWork(action, ticks));
        }
    }

    @SubscribeEvent
    public void tick(ServerTickEvent.Post event) {

        List<ScheduledWork> ready = new ArrayList<>();

        workQueue.forEach(work -> {
            work.ticksLeft--;
            if (work.ticksLeft <= 0) {
                ready.add(work);
            }
        });

        // Remove first, then run: anything a task queues while running waits for the next tick
        workQueue.removeAll(ready);
        ready.forEach(work -> work.action.run());
    }

}
