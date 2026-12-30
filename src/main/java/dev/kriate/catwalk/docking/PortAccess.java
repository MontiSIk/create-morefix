package dev.kriate.catwalk.docking;
public interface PortAccess {
    net.minecraft.nbt.CompoundTag morefix$savedBinding();
    void morefix$clearConstraint();
    void morefix$locked();
    void morefix$clearWaiting();
    void morefix$disconnectDetached();
}
