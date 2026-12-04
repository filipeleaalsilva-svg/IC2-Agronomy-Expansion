package br.cropmanager;

import br.cropmanager.projector.MultiblockProjectorItem;
import br.cropmanager.projector.MultiblockProjectorData;
import br.cropmanager.chest.inventory.PortableCropInventory;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.*;
import net.minecraftforge.fml.relauncher.Side;

/**
 * Canal de rede ({@link SimpleNetworkWrapper}) responsável pela sincronização cliente-servidor
 * de estados de máquina, ações de interface, leitura da sonda e buscas no Baú de Dados.
 */
public final class ManagerNetwork {
    public static final SimpleNetworkWrapper CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel(CropManager.ID);
    private ManagerNetwork() {}
    /** Registra todas as mensagens cliente-servidor e servidor-cliente do mod. */
    public static void init() {
        CHANNEL.registerMessage(SettingsHandler.class, Settings.class, 0, Side.SERVER);
        CHANNEL.registerMessage(StateHandler.class, State.class, 1, Side.CLIENT);
        CHANNEL.registerMessage(ActionHandler.class, Action.class, 2, Side.SERVER);
        CHANNEL.registerMessage(ReadoutHandler.class, Readout.class, 3, Side.CLIENT);
        CHANNEL.registerMessage(br.cropmanager.chest.network.ChestMessage.Handler.class,
                br.cropmanager.chest.network.ChestMessage.class, 4, Side.SERVER);
        CHANNEL.registerMessage(br.cropmanager.chest.network.ChestSettingsMessage.Handler.class,
                br.cropmanager.chest.network.ChestSettingsMessage.class, 5, Side.CLIENT);
        CHANNEL.registerMessage(br.cropmanager.chest.network.ChestViewMessage.Handler.class,
                br.cropmanager.chest.network.ChestViewMessage.class, 6, Side.CLIENT);
        CHANNEL.registerMessage(ToggleSeedPickup.Handler.class, ToggleSeedPickup.class, 7, Side.SERVER);
        CHANNEL.registerMessage(ProjectorAction.Handler.class, ProjectorAction.class, 8, Side.SERVER);
        CHANNEL.registerMessage(RouterFilter.Handler.class, RouterFilter.class, 9, Side.SERVER);
        CHANNEL.registerMessage(CableAction.Handler.class, CableAction.class, 10, Side.SERVER);
        CHANNEL.registerMessage(CableState.Handler.class, CableState.class, 11, Side.CLIENT);
        CHANNEL.registerMessage(CableFilterUpdate.Handler.class, CableFilterUpdate.class, 12, Side.SERVER);
    }

    public static final class ToggleSeedPickup implements IMessage {
        @Override public void fromBytes(ByteBuf buffer) { }
        @Override public void toBytes(ByteBuf buffer) { }

        public static final class Handler implements IMessageHandler<ToggleSeedPickup, IMessage> {
            @Override public IMessage onMessage(ToggleSeedPickup message, MessageContext context) {
                EntityPlayerMP player = context.getServerHandler().player;
                player.getServerWorld().addScheduledTask(() -> {
                    if (player.isSpectator() || !player.isEntityAlive()
                            || player.openContainer != player.inventoryContainer) return;
                    PortableCropInventory portable = PortableCropInventory.open(player, player.inventory.currentItem);
                    if (portable == null) portable = PortableCropInventory.open(player, 40);
                    if (portable == null) return;
                    boolean enabled = !portable.isPickupEnabled();
                    portable.setPickupEnabled(enabled);
                    player.sendStatusMessage(new TextComponentTranslation(enabled
                            ? "cropdatabasechest.pickup.tooltip_on" : "cropdatabasechest.pickup.tooltip_off"), true);
                });
                return null;
            }
        }
    }
    public static final class Settings implements IMessage {
        private BlockPos pos;
        private int window, control;
        public Settings() {}
        public Settings(ManagerTile tile, int window, int control) {
            this.pos = tile.getPos(); this.window = window; this.control = control;
        }
        @Override public void fromBytes(ByteBuf b) { pos = BlockPos.fromLong(b.readLong()); window = b.readInt(); control = b.readInt(); }
        @Override public void toBytes(ByteBuf b) { b.writeLong(pos.toLong()); b.writeInt(window); b.writeInt(control); }
    }
    public static final class SettingsHandler implements IMessageHandler<Settings, IMessage> {
        @Override public IMessage onMessage(Settings message, MessageContext context) {
            EntityPlayerMP player = context.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> {
                if (!(player.openContainer instanceof ManagerContainer) || player.openContainer.windowId != message.window) return;
                ManagerTile tile = ((ManagerContainer) player.openContainer).machine;
                if (tile.getWorld() == player.world && tile.getPos().equals(message.pos) && tile.usable(player)) {
                    int[] settings = message.control == 0
                            ? ManagerSettings.applyControl(message.control, tile.radius, tile.layers, tile.functions, ManagerConfig.maxRadius)
                            : null;
                    if (settings != null) tile.settings(settings[0], settings[1], settings[2]);
                    // Also returns unchanged authoritative settings when a request is rejected.
                    CHANNEL.sendTo(new State(tile.getPos(), player.openContainer.windowId, tile.guiState()), player);
                }
            });
            return null;
        }
    }
    public static final class Action implements IMessage {
        private BlockPos pos; private int window, action;
        public Action() {}
        public Action(FarmTile tile, int window, int action) { pos = tile.getPos(); this.window = window; this.action = action; }
        public void fromBytes(ByteBuf b) { pos = BlockPos.fromLong(b.readLong()); window = b.readInt(); action = b.readInt(); }
        public void toBytes(ByteBuf b) { b.writeLong(pos.toLong()); b.writeInt(window); b.writeInt(action); }
    }
    public static final class ActionHandler implements IMessageHandler<Action, IMessage> {
        public IMessage onMessage(Action message, MessageContext context) {
            EntityPlayerMP player = context.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> {
                FarmTile tile = FarmTile.openMachine(player);
                if (tile != null && player.openContainer.windowId == message.window && tile.getPos().equals(message.pos) && tile.usable(player)) {
                    tile.control(message.action, player);
                    CHANNEL.sendTo(new State(tile.getPos(), message.window, tile.guiState()), player);
                }
            }); return null;
        }
    }
    public static final class Readout implements IMessage {
        public NBTTagCompound tag;
        public Readout() {}
        public Readout(NBTTagCompound tag) { this.tag = tag; }
        public void fromBytes(ByteBuf b) { tag = ByteBufUtils.readTag(b); }
        public void toBytes(ByteBuf b) { ByteBufUtils.writeTag(b, tag); }
    }
    public static final class ReadoutHandler implements IMessageHandler<Readout, IMessage> {
        public IMessage onMessage(Readout message, MessageContext context) { CropManager.proxy.showReadout(message.tag); return null; }
    }
    public static final class State implements IMessage {
        public BlockPos pos;
        public int window;
        public NBTTagCompound tag;
        public State() {}
        public State(BlockPos pos, int window, NBTTagCompound tag) { this.pos = pos; this.window = window; this.tag = tag; }
        @Override public void fromBytes(ByteBuf b) { pos = BlockPos.fromLong(b.readLong()); window = b.readInt(); tag = ByteBufUtils.readTag(b); }
        @Override public void toBytes(ByteBuf b) { b.writeLong(pos.toLong()); b.writeInt(window); ByteBufUtils.writeTag(b, tag); }
    }
    public static final class StateHandler implements IMessageHandler<State, IMessage> {
        @Override public IMessage onMessage(State message, MessageContext context) { CropManager.proxy.receiveState(message); return null; }
    }

    public static final class ProjectorAction implements IMessage {
        public static final int SELECT_BLUEPRINT = 0;
        public static final int ROTATE = 1;
        public static final int SET_LAYER = 2;
        public static final int CLEAR_ANCHOR = 3;
        public static final int INSTANT_BUILD = 4;

        private int handOrdinal;
        private int action;
        private int value;

        public ProjectorAction() {}

        public ProjectorAction(net.minecraft.util.EnumHand hand, int action, int value) {
            this.handOrdinal = hand == net.minecraft.util.EnumHand.OFF_HAND ? 1 : 0;
            this.action = action;
            this.value = value;
        }

        @Override public void fromBytes(ByteBuf b) {
            handOrdinal = b.readByte();
            action = b.readByte();
            value = b.readInt();
        }

        @Override public void toBytes(ByteBuf b) {
            b.writeByte(handOrdinal);
            b.writeByte(action);
            b.writeInt(value);
        }

        public static final class Handler implements IMessageHandler<ProjectorAction, IMessage> {
            @Override public IMessage onMessage(ProjectorAction message, MessageContext context) {
                EntityPlayerMP player = context.getServerHandler().player;
                player.getServerWorld().addScheduledTask(() -> {
                    if (!player.isEntityAlive() || player.isSpectator() || player.openContainer == null
                            || !player.openContainer.canInteractWith(player)) return;
                    if (message.handOrdinal != 0 && message.handOrdinal != 1) return;
                    net.minecraft.util.EnumHand hand = message.handOrdinal == 1
                            ? net.minecraft.util.EnumHand.OFF_HAND : net.minecraft.util.EnumHand.MAIN_HAND;
                    net.minecraft.item.ItemStack stack = player.getHeldItem(hand);
                    if (stack.isEmpty() || stack.getItem() != CropManager.MULTIBLOCK_PROJECTOR) return;

                    switch (message.action) {
                        case SELECT_BLUEPRINT:
                            MultiblockBlueprintStructure.Blueprint bp =
                                    MultiblockBlueprintStructure.Blueprint.byOrdinal(message.value);
                            MultiblockProjectorData.setBlueprint(stack, bp);
                            MultiblockProjectorData.setViewLayer(stack, -1);
                            break;
                        case ROTATE:
                            MultiblockProjectorData.rotateClockwise(stack);
                            break;
                        case SET_LAYER:
                            MultiblockProjectorData.setViewLayer(stack, message.value);
                            break;
                        case CLEAR_ANCHOR:
                            MultiblockProjectorData.clearAnchor(stack);
                            player.sendStatusMessage(new TextComponentTranslation("cropmanager.projector.cleared"), true);
                            break;
                        case INSTANT_BUILD:
                            if (!MultiblockProjectorData.isAnchored(stack)
                                    || MultiblockProjectorData.getAnchorDim(stack) != player.world.provider.getDimension()) {
                                player.sendStatusMessage(new TextComponentTranslation("cropmanager.projector.not_anchored"), true);
                                break;
                            }
                            BlockPos anchor = MultiblockProjectorData.getAnchorPos(stack);
                            double maxRange = Math.max(8, ManagerConfig.projectorMaxRange);
                            if (anchor == null || player.getDistanceSqToCenter(anchor) > maxRange * maxRange) {
                                player.sendStatusMessage(new TextComponentTranslation("cropmanager.projector.no_permission"), true);
                                break;
                            }
                            MultiblockBlueprintStructure.Blueprint selected = MultiblockProjectorData.getBlueprint(stack);
                            net.minecraft.util.EnumFacing front = MultiblockProjectorData.getLockedFacing(stack);
                            MultiblockProjectorBuilder.BuildResult result = MultiblockProjectorBuilder.tryInstantBuild(
                                    player.world, player, anchor, front, selected, hand, net.minecraft.util.EnumFacing.UP);
                            if (result.status == MultiblockProjectorBuilder.Status.BUILT
                                    || result.status == MultiblockProjectorBuilder.Status.ALREADY_COMPLETE) {
                                MultiblockProjectorData.clearAnchor(stack);
                            }
                            player.sendStatusMessage(MultiblockProjectorItem.formatBuildMessage(selected, result), true);
                            break;
                        default:
                            break;
                    }
                    player.inventory.markDirty();
                });
                return null;
            }
        }
    }

    /** Sets or clears a per-face fluid filter on a Fluid Pipe Router (supports HEI ghost drag-and-drop). */
    public static final class RouterFilter implements IMessage {
        private BlockPos pos;
        private int window;
        private int faceIndex;
        private String fluidName;

        public RouterFilter() {}

        public RouterFilter(FluidPipeTile tile, int window, net.minecraft.util.EnumFacing face,
                @javax.annotation.Nullable net.minecraftforge.fluids.FluidStack fluid) {
            this.pos = tile.getPos();
            this.window = window;
            this.faceIndex = face.getIndex();
            this.fluidName = (fluid != null && fluid.getFluid() != null)
                    ? net.minecraftforge.fluids.FluidRegistry.getFluidName(fluid.getFluid()) : "";
            if (this.fluidName == null) this.fluidName = "";
        }

        @Override public void fromBytes(ByteBuf b) {
            pos = BlockPos.fromLong(b.readLong());
            window = b.readInt();
            faceIndex = b.readByte();
            fluidName = ByteBufUtils.readUTF8String(b);
        }

        @Override public void toBytes(ByteBuf b) {
            b.writeLong(pos.toLong());
            b.writeInt(window);
            b.writeByte(faceIndex);
            ByteBufUtils.writeUTF8String(b, fluidName != null ? fluidName : "");
        }

        public static final class Handler implements IMessageHandler<RouterFilter, IMessage> {
            @Override public IMessage onMessage(RouterFilter message, MessageContext context) {
                EntityPlayerMP player = context.getServerHandler().player;
                player.getServerWorld().addScheduledTask(() -> {
                    FarmTile tile = FarmTile.openMachine(player);
                    if (!(tile instanceof FluidPipeTile)) return;
                    FluidPipeTile router = (FluidPipeTile) tile;
                    if (player.openContainer.windowId != message.window
                            || !router.getPos().equals(message.pos)
                            || router.kind != FluidPipeBlock.Kind.ROUTER
                            || !router.usable(player)) return;
                    if (message.faceIndex < 0 || message.faceIndex >= 6) return;
                    net.minecraft.util.EnumFacing face = net.minecraft.util.EnumFacing.byIndex(message.faceIndex);
                    net.minecraftforge.fluids.Fluid fluid = (message.fluidName == null || message.fluidName.isEmpty())
                            ? null : net.minecraftforge.fluids.FluidRegistry.getFluid(message.fluidName);
                    router.setRouterFilter(face, fluid == null ? null : new net.minecraftforge.fluids.FluidStack(fluid, 1));
                    CHANNEL.sendTo(new State(router.getPos(), message.window, router.guiState()), player);
                });
                return null;
            }
        }
    }

    public static final class CableAction implements IMessage {
        static final int SET_VIEW = 0;
        static final int TOGGLE_INPUT = 1;
        static final int TOGGLE_OUTPUT = 2;
        static final int SET_INPUT_CHANNEL = 3;
        static final int SET_OUTPUT_CHANNEL = 4;
        static final int PRIORITY_DELTA = 5;
        static final int CYCLE_DISTRIBUTION = 6;
        static final int CYCLE_REDSTONE = 7;
        static final int CYCLE_TICK = 8;
        static final int LIMITER_DELTA = 9;

        private BlockPos pos;
        private int window;
        private int faceIndex;
        private boolean fluidTab;
        private int action;
        private int arg;

        public CableAction() {}
        public CableAction(BlockPos pos, int window, int faceIndex, boolean fluidTab, int action, int arg) {
            this.pos = pos;
            this.window = window;
            this.faceIndex = faceIndex;
            this.fluidTab = fluidTab;
            this.action = action;
            this.arg = arg;
        }

        @Override public void fromBytes(ByteBuf b) {
            pos = BlockPos.fromLong(b.readLong());
            window = b.readInt();
            faceIndex = b.readByte();
            fluidTab = b.readBoolean();
            action = b.readByte();
            arg = b.readInt();
        }

        @Override public void toBytes(ByteBuf b) {
            b.writeLong(pos.toLong());
            b.writeInt(window);
            b.writeByte(faceIndex);
            b.writeBoolean(fluidTab);
            b.writeByte(action);
            b.writeInt(arg);
        }

        public static final class Handler implements IMessageHandler<CableAction, IMessage> {
            @Override public IMessage onMessage(CableAction msg, MessageContext ctx) {
                EntityPlayerMP player = ctx.getServerHandler().player;
                player.getServerWorld().addScheduledTask(() -> {
                    if (!(player.openContainer instanceof HybridFiberCableContainer)) return;
                    HybridFiberCableContainer cont = (HybridFiberCableContainer) player.openContainer;
                    if (cont.windowId != msg.window || !cont.cable.getPos().equals(msg.pos) || !cont.cable.usable(player)) return;
                    if (msg.faceIndex < 0 || msg.faceIndex >= 6) return;

                    net.minecraft.util.EnumFacing face = net.minecraft.util.EnumFacing.byIndex(msg.faceIndex);
                    cont.activeFace = face;
                    cont.fluidTab = msg.fluidTab;
                    HybridFiberConfig.DomainConfig dc = cont.cable.config.domain(face, msg.fluidTab);
                    switch (msg.action) {
                        case TOGGLE_INPUT: dc.inputEnabled = !dc.inputEnabled; break;
                        case TOGGLE_OUTPUT: dc.outputEnabled = !dc.outputEnabled; break;
                        case SET_INPUT_CHANNEL: dc.setInputChannel(msg.arg); break;
                        case SET_OUTPUT_CHANNEL: dc.setOutputChannel(msg.arg); break;
                        case PRIORITY_DELTA: dc.setPriority(dc.priority + Math.max(-100, Math.min(100, msg.arg))); break;
                        case CYCLE_DISTRIBUTION: dc.cycleDistributionMode(); break;
                        case CYCLE_REDSTONE: dc.cycleRedstoneMode(); break;
                        case CYCLE_TICK: dc.cycleTickInterval(); break;
                        case LIMITER_DELTA: {
                            net.minecraft.item.ItemStack lim = CableUpgradeItem.findLimiter(dc.upgrade0(), dc.upgrade1());
                            if (!lim.isEmpty()) {
                                int def = msg.fluidTab ? CableUpgradeItem.BASE_FLUID_RATE : CableUpgradeItem.BASE_ITEM_RATE;
                                int cur = CableUpgradeItem.getExtractLimit(lim, def);
                                CableUpgradeItem.setExtractLimit(lim, cur + Math.max(-1000, Math.min(1000, msg.arg)));
                            }
                            break;
                        }
                        default: break;
                    }
                    cont.cable.invalidateNetwork();
                    cont.cable.syncSettings();
                    cont.detectAndSendChanges();
                    CHANNEL.sendTo(new CableState(cont.cable.getPos(), cont.windowId, cont.cable.writeToNBT(new NBTTagCompound())), player);
                });
                return null;
            }
        }
    }

    public static final class CableState implements IMessage {
        BlockPos pos;
        int window;
        NBTTagCompound tag;

        public CableState() {}
        public CableState(BlockPos pos, int window, NBTTagCompound tag) {
            this.pos = pos;
            this.window = window;
            this.tag = tag;
        }

        @Override public void fromBytes(ByteBuf b) {
            pos = BlockPos.fromLong(b.readLong());
            window = b.readInt();
            tag = ByteBufUtils.readTag(b);
        }

        @Override public void toBytes(ByteBuf b) {
            b.writeLong(pos.toLong());
            b.writeInt(window);
            ByteBufUtils.writeTag(b, tag);
        }

        public static final class Handler implements IMessageHandler<CableState, IMessage> {
            @Override public IMessage onMessage(CableState message, MessageContext ctx) {
                CropManager.proxy.receiveCableState(message);
                return null;
            }
        }
    }

    public static final class CableFilterUpdate implements IMessage {
        private static final int OP_FLAG = 0;
        private static final int OP_SLOT = 1;
        private static final int OP_LIMIT = 2;

        private int window;
        private int op;
        private int index;
        private int value;
        private net.minecraft.item.ItemStack itemSample = net.minecraft.item.ItemStack.EMPTY;
        private String fluidName = "";

        public CableFilterUpdate() {}

        static CableFilterUpdate toggleFlag(int window, int flagIndex) {
            CableFilterUpdate m = new CableFilterUpdate();
            m.window = window; m.op = OP_FLAG; m.index = flagIndex;
            return m;
        }

        static CableFilterUpdate setSlot(int window, int slotIndex, net.minecraft.item.ItemStack item,
                @javax.annotation.Nullable net.minecraftforge.fluids.FluidStack fluid) {
            CableFilterUpdate m = new CableFilterUpdate();
            m.window = window; m.op = OP_SLOT; m.index = slotIndex;
            if (item != null && !item.isEmpty()) {
                m.itemSample = item.copy();
                m.itemSample.setCount(1);
            }
            if (fluid != null && fluid.getFluid() != null) {
                m.fluidName = fluid.getFluid().getName();
            }
            return m;
        }

        static CableFilterUpdate limitDelta(int window, int slotIndex, int delta) {
            CableFilterUpdate m = new CableFilterUpdate();
            m.window = window; m.op = OP_LIMIT; m.index = slotIndex; m.value = delta;
            return m;
        }

        @Override public void fromBytes(ByteBuf b) {
            window = b.readInt();
            op = b.readByte();
            index = b.readByte();
            value = b.readInt();
            itemSample = ByteBufUtils.readItemStack(b);
            fluidName = ByteBufUtils.readUTF8String(b);
        }

        @Override public void toBytes(ByteBuf b) {
            b.writeInt(window);
            b.writeByte(op);
            b.writeByte(index);
            b.writeInt(value);
            ByteBufUtils.writeItemStack(b, itemSample);
            ByteBufUtils.writeUTF8String(b, fluidName != null ? fluidName : "");
        }

        public static final class Handler implements IMessageHandler<CableFilterUpdate, IMessage> {
            @Override public IMessage onMessage(CableFilterUpdate msg, MessageContext ctx) {
                EntityPlayerMP player = ctx.getServerHandler().player;
                player.getServerWorld().addScheduledTask(() -> {
                    if (!(player.openContainer instanceof CableFilterContainer)) return;
                    CableFilterContainer cont = (CableFilterContainer) player.openContainer;
                    if (cont.windowId != msg.window || !cont.canInteractWith(player)) return;
                    if (msg.op == OP_FLAG) {
                        cont.applyToggleFlag(msg.index);
                    } else if (msg.op == OP_SLOT) {
                        net.minecraftforge.fluids.Fluid f = (msg.fluidName != null && !msg.fluidName.isEmpty())
                                ? net.minecraftforge.fluids.FluidRegistry.getFluid(msg.fluidName) : null;
                        net.minecraftforge.fluids.FluidStack fs = f != null ? new net.minecraftforge.fluids.FluidStack(f, 1) : null;
                        cont.applyGhostSlot(msg.index, msg.itemSample, fs);
                    } else if (msg.op == OP_LIMIT) {
                        cont.applyLimitDelta(msg.index, Math.max(-100, Math.min(100, msg.value)));
                    }
                    cont.detectAndSendChanges();
                });
                return null;
            }
        }
    }
}
